package com.opsflow.identity.application;

import com.opsflow.audit.domain.AuditEvent;
import com.opsflow.audit.infrastructure.AuditEventRepository;
import com.opsflow.common.api.ApiException;
import com.opsflow.common.api.PagedResponse;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.identity.api.CreateUserPayload;
import com.opsflow.identity.api.UpdateUserPayload;
import com.opsflow.identity.api.UserResponse;
import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.RefreshTokenRepository;
import com.opsflow.identity.infrastructure.UserRepository;
import com.opsflow.organisation.infrastructure.DepartmentRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class UserAdminService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditEventRepository auditEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserAdminService(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuditEventRepository auditEventRepository,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditEventRepository = auditEventRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> search(
            UserRole role,
            UUID departmentId,
            Boolean active,
            String search,
            int page,
            int size,
            UserPrincipal actor
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        UUID scopedDept = actor.role() == UserRole.ADMIN ? departmentId : actor.departmentId();

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (scopedDept != null) {
                predicates.add(cb.equal(root.get("departmentId"), scopedDept));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(root.get("displayName")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return PagedResponse.from(
                userRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by("displayName")))
                        .map(UserResponse::from)
        );
    }

    @Transactional
    public UserResponse create(CreateUserPayload payload, UserPrincipal actor, String correlationId) {
        String email = payload.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Conflict",
                    "A user with this email already exists.", "USER_EMAIL_CONFLICT");
        }
        if (payload.departmentId() != null && !departmentRepository.existsById(payload.departmentId())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Department",
                    "The specified department does not exist.", "INVALID_DEPARTMENT");
        }

        Instant now = clock.instant();
        User saved = userRepository.saveAndFlush(new User(
                UUID.randomUUID(),
                email,
                passwordEncoder.encode(payload.password()),
                payload.displayName().trim(),
                payload.role(),
                payload.departmentId(),
                payload.active(),
                now
        ));

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "USER_CREATED",
                "USER",
                saved.getId(),
                "Created user " + saved.getEmail(),
                Map.of("role", saved.getRole().name(), "active", saved.isActive()),
                correlationId,
                now
        ));
        return UserResponse.from(saved);
    }

    @Transactional
    public UserResponse update(UUID id, UpdateUserPayload payload, UserPrincipal actor, String correlationId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "User not found.", "USER_NOT_FOUND"));
        if (payload.departmentId() != null && !departmentRepository.existsById(payload.departmentId())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Department",
                    "The specified department does not exist.", "INVALID_DEPARTMENT");
        }

        Instant now = clock.instant();
        boolean wasActive = user.isActive();
        user.updateProfile(payload.displayName().trim(), payload.role(), payload.departmentId(), payload.active(), now);
        User saved = userRepository.saveAndFlush(user);

        if (wasActive && !saved.isActive()) {
            refreshTokenRepository.revokeAllActiveForUser(saved.getId(), now);
        }

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "USER_UPDATED",
                "USER",
                saved.getId(),
                "Updated user " + saved.getEmail(),
                Map.of("role", saved.getRole().name(), "active", saved.isActive()),
                correlationId,
                now
        ));
        return UserResponse.from(saved);
    }
}
