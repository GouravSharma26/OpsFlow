package com.opsflow.persistence;

import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
import com.opsflow.organisation.domain.RequestCategory;
import com.opsflow.organisation.infrastructure.RequestCategoryRepository;
import com.opsflow.requests.domain.RequestPriority;
import com.opsflow.requests.domain.ServiceRequest;
import com.opsflow.requests.infrastructure.ServiceRequestRepository;
import com.opsflow.support.PostgresIntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class SchemaConstraintsIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RequestCategoryRepository categoryRepository;

    @Autowired
    private ServiceRequestRepository requestRepository;

    @Autowired
    private Clock clock;

    @Test
    void flywayAppliedCoreSchemaMigration() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = true",
                Integer.class
        );
        assertThat(count).isNotNull().isGreaterThanOrEqualTo(1);
    }

    @Test
    void duplicateUserEmailViolatesUniqueConstraint() {
        Instant now = clock.instant();
        String email = "unique-" + UUID.randomUUID() + "@opsflow.local";
        userRepository.saveAndFlush(new User(
                UUID.randomUUID(), email, "hash1", "User One", UserRole.REQUESTER, null, true, now
        ));

        assertThatThrownBy(() -> userRepository.saveAndFlush(new User(
                UUID.randomUUID(), email, "hash2", "User Two", UserRole.REQUESTER, null, true, now
        ))).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void serviceRequestRequiresValidForeignKeysAndEnforcesResolvedCheckConstraint() {
        Instant now = clock.instant();
        UUID missingCategory = UUID.randomUUID();
        UUID missingRequester = UUID.randomUUID();

        assertThatThrownBy(() -> requestRepository.saveAndFlush(new ServiceRequest(
                UUID.randomUUID(),
                "OPS-TEST-90001",
                "Broken FK",
                "Should fail FK",
                missingCategory,
                RequestPriority.MEDIUM,
                missingRequester,
                null,
                now
        ))).isInstanceOf(DataIntegrityViolationException.class);

        User requester = userRepository.saveAndFlush(new User(
                UUID.randomUUID(),
                "req-" + UUID.randomUUID() + "@opsflow.local",
                "hash",
                "Requester",
                UserRole.REQUESTER,
                null,
                true,
                now
        ));
        RequestCategory category = categoryRepository.saveAndFlush(new RequestCategory(
                UUID.randomUUID(),
                "CAT_" + UUID.randomUUID().toString().substring(0, 8),
                "Hardware",
                "Hardware requests",
                true,
                false,
                now
        ));

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO service_requests
                    (id, request_key, title, description, category_id, priority, status, requester_id, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, 'HIGH', 'RESOLVED', ?, 0, ?, ?)
                """,
                UUID.randomUUID(),
                "OPS-TEST-90002",
                "Missing resolution summary",
                "Should violate check constraint",
                category.getId(),
                requester.getId(),
                java.sql.Timestamp.from(now),
                java.sql.Timestamp.from(now)
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void serviceRequestOptimisticLockingRejectsStaleUpdate() {
        Instant now = clock.instant();
        User requester = userRepository.saveAndFlush(new User(
                UUID.randomUUID(),
                "lock-" + UUID.randomUUID() + "@opsflow.local",
                "hash",
                "Lock Tester",
                UserRole.REQUESTER,
                null,
                true,
                now
        ));
        RequestCategory category = categoryRepository.saveAndFlush(new RequestCategory(
                UUID.randomUUID(),
                "LOCK_" + UUID.randomUUID().toString().substring(0, 8),
                "Lock Category",
                "Test",
                true,
                false,
                now
        ));

        ServiceRequest saved = requestRepository.saveAndFlush(new ServiceRequest(
                UUID.randomUUID(),
                "OPS-LOCK-" + UUID.randomUUID().toString().substring(0, 6),
                "Initial Title",
                "Initial Description",
                category.getId(),
                RequestPriority.LOW,
                requester.getId(),
                null,
                now
        ));

        ServiceRequest copyA = requestRepository.findById(saved.getId()).orElseThrow();
        ServiceRequest copyB = requestRepository.findById(saved.getId()).orElseThrow();

        copyA.updateDraft("Updated by A", "Desc A", category.getId(), RequestPriority.MEDIUM, now.plusSeconds(5));
        requestRepository.saveAndFlush(copyA);

        copyB.updateDraft("Updated by B", "Desc B", category.getId(), RequestPriority.HIGH, now.plusSeconds(10));
        assertThatThrownBy(() -> requestRepository.saveAndFlush(copyB))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }
}
