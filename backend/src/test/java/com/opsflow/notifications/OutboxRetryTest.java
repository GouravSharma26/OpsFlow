package com.opsflow.notifications;

import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
import com.opsflow.notifications.application.EmailSender;
import com.opsflow.notifications.application.OutboxPublisher;
import com.opsflow.notifications.domain.OutboxEvent;
import com.opsflow.notifications.domain.OutboxStatus;
import com.opsflow.notifications.infrastructure.OutboxEventRepository;
import com.opsflow.support.PostgresIntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(properties = "app.scheduling.enabled=false")
class OutboxRetryTest extends PostgresIntegrationTestBase {

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private OutboxPublisher outboxPublisher;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Clock clock;

    @MockitoBean
    private EmailSender emailSender;

    @Test
    void retriesAndMarksFailedAfterMaxAttemptsWithSanitizedErrorCode() {
        doThrow(new IllegalStateException("SMTP_DOWN_WITH_SENSITIVE_DETAIL"))
                .when(emailSender).send(any(), anyString(), anyString());

        Instant now = clock.instant();
        User recipient = userRepository.saveAndFlush(new User(
                UUID.randomUUID(),
                "retry-" + UUID.randomUUID() + "@opsflow.local",
                passwordEncoder.encode("TestPass!2026"),
                "Retry User",
                UserRole.REQUESTER,
                null,
                true,
                now
        ));

        OutboxEvent event = outboxEventRepository.saveAndFlush(new OutboxEvent(
                UUID.randomUUID(),
                "SLA_ESCALATED",
                "SERVICE_REQUEST",
                UUID.randomUUID(),
                "RETRY_TEST:" + UUID.randomUUID(),
                Map.of("requesterId", recipient.getId().toString(), "requestKey", "OPS-2026-99999"),
                now.minusSeconds(1),
                now
        ));

        // First attempt fails -> stays PENDING with attemptCount=1 and sanitized error code
        outboxPublisher.publishPending();
        OutboxEvent afterFirst = outboxEventRepository.findById(event.getId()).orElseThrow();
        assertThat(afterFirst.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(afterFirst.getAttemptCount()).isEqualTo(1);
        assertThat(afterFirst.getLastErrorCode()).isEqualTo("IllegalStateException");

        // Simulate 4 more failures by resetting availableAt via recordFailure path
        for (int i = 0; i < 4; i++) {
            afterFirst.recordFailure("IllegalStateException", now.minusSeconds(1), now, 5);
        }
        assertThat(afterFirst.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(afterFirst.getAttemptCount()).isEqualTo(5);
    }
}
