package com.opsflow.sla.application;

import com.opsflow.audit.domain.AuditEvent;
import com.opsflow.audit.infrastructure.AuditEventRepository;
import com.opsflow.common.api.ApiException;
import com.opsflow.common.api.PagedResponse;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.notifications.domain.OutboxEvent;
import com.opsflow.notifications.infrastructure.OutboxEventRepository;
import com.opsflow.requests.api.ServiceRequestResponse;
import com.opsflow.requests.domain.RequestStatus;
import com.opsflow.requests.domain.ServiceRequest;
import com.opsflow.requests.infrastructure.ServiceRequestRepository;
import com.opsflow.sla.api.CreateSlaPolicyPayload;
import com.opsflow.sla.api.SlaPolicyResponse;
import com.opsflow.sla.api.UpdateSlaPolicyPayload;
import com.opsflow.sla.domain.SlaPolicy;
import com.opsflow.sla.infrastructure.SlaPolicyRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class SlaService {

    private static final Set<RequestStatus> TERMINAL_STATUSES = EnumSet.of(
            RequestStatus.RESOLVED,
            RequestStatus.CLOSED,
            RequestStatus.REJECTED,
            RequestStatus.CANCELLED
    );

    private final SlaPolicyRepository policyRepository;
    private final ServiceRequestRepository requestRepository;
    private final AuditEventRepository auditEventRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final Clock clock;

    public SlaService(
            SlaPolicyRepository policyRepository,
            ServiceRequestRepository requestRepository,
            AuditEventRepository auditEventRepository,
            OutboxEventRepository outboxEventRepository,
            Clock clock
    ) {
        this.policyRepository = policyRepository;
        this.requestRepository = requestRepository;
        this.auditEventRepository = auditEventRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.clock = clock;
    }

    /**
     * Assigns deterministic UTC SLA deadline starting at request submission.
     */
    @Transactional(readOnly = true)
    public void assignDeadlineOnSubmit(ServiceRequest request, Instant submittedAt) {
        policyRepository.findFirstByPriorityAndActiveTrue(request.getPriority())
                .ifPresent(policy -> {
                    Instant dueAt = submittedAt.plus(Duration.ofMinutes(policy.getTargetResolutionMinutes()));
                    request.assignSlaDueAt(dueAt);
                });
    }

    /**
     * Scans overdue unescalated requests and emits idempotent audit + outbox escalation events.
     */
    @Scheduled(fixedDelayString = "${app.sla.scan-interval-ms:60000}")
    @Transactional
    public int scanAndEscalateOverdueRequests() {
        Instant now = clock.instant();
        List<ServiceRequest> overdue = requestRepository.findOverdueUnescalated(
                now, TERMINAL_STATUSES, PageRequest.of(0, 100));

        for (ServiceRequest request : overdue) {
            request.markSlaEscalated(now);
            requestRepository.save(request);

            auditEventRepository.save(new AuditEvent(
                    UUID.randomUUID(),
                    null,
                    "SLA_ESCALATED",
                    "SERVICE_REQUEST",
                    request.getId(),
                    "SLA deadline breached for " + request.getRequestKey(),
                    Map.of("slaDueAt", request.getSlaDueAt().toString()),
                    null,
                    now
            ));

            outboxEventRepository.save(new OutboxEvent(
                    UUID.randomUUID(),
                    "SLA_ESCALATED",
                    "SERVICE_REQUEST",
                    request.getId(),
                    "SLA_ESCALATED:" + request.getId(),
                    Map.of(
                            "requestId", request.getId().toString(),
                            "requestKey", request.getRequestKey(),
                            "requesterId", request.getRequesterId().toString(),
                            "assigneeId", request.getAssigneeId() != null ? request.getAssigneeId().toString() : "",
                            "slaDueAt", request.getSlaDueAt().toString()
                    ),
                    now,
                    now
            ));
        }
        return overdue.size();
    }

    @Transactional(readOnly = true)
    public PagedResponse<ServiceRequestResponse> listOverdue(int page, int size, UserPrincipal actor) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        UUID deptScope = actor.role() == UserRole.ADMIN ? null : actor.departmentId();
        if (actor.role() != UserRole.ADMIN && deptScope == null) {
            return new PagedResponse<>(List.of(), safePage, safeSize, 0, 0);
        }
        return PagedResponse.from(
                requestRepository.findOverdue(
                        clock.instant(), TERMINAL_STATUSES, deptScope, PageRequest.of(safePage, safeSize))
                        .map(ServiceRequestResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public List<SlaPolicyResponse> listPolicies() {
        return policyRepository.findAllByOrderByPriorityAscCreatedAtDesc().stream()
                .map(SlaPolicyResponse::from)
                .toList();
    }

    @Transactional
    public SlaPolicyResponse createPolicy(
            CreateSlaPolicyPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        Instant now = clock.instant();
        policyRepository.findFirstByPriorityAndActiveTrue(payload.priority())
                .ifPresent(existing -> {
                    existing.update(
                            existing.getName(),
                            existing.getTargetResolutionMinutes(),
                            existing.getEscalateAfterMinutes(),
                            false,
                            now
                    );
                    policyRepository.saveAndFlush(existing);
                });

        SlaPolicy created = policyRepository.saveAndFlush(new SlaPolicy(
                UUID.randomUUID(),
                payload.name().trim(),
                payload.priority(),
                payload.targetResolutionMinutes(),
                payload.escalateAfterMinutes(),
                true,
                now
        ));

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "SLA_POLICY_CREATED",
                "SLA_POLICY",
                created.getId(),
                "Created SLA policy for " + created.getPriority(),
                Map.of("targetResolutionMinutes", created.getTargetResolutionMinutes()),
                correlationId,
                now
        ));
        return SlaPolicyResponse.from(created);
    }

    @Transactional
    public SlaPolicyResponse updatePolicy(
            UUID id,
            UpdateSlaPolicyPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        SlaPolicy policy = policyRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "SLA policy not found.", "SLA_POLICY_NOT_FOUND"));
        Instant now = clock.instant();
        policy.update(
                payload.name().trim(),
                payload.targetResolutionMinutes(),
                payload.escalateAfterMinutes(),
                payload.active(),
                now
        );
        SlaPolicy saved = policyRepository.saveAndFlush(policy);

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "SLA_POLICY_UPDATED",
                "SLA_POLICY",
                saved.getId(),
                "Updated SLA policy " + saved.getName(),
                Map.of("active", saved.isActive(), "targetResolutionMinutes", saved.getTargetResolutionMinutes()),
                correlationId,
                now
        ));
        return SlaPolicyResponse.from(saved);
    }
}
