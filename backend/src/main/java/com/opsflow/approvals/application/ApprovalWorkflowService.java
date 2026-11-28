package com.opsflow.approvals.application;

import com.opsflow.approvals.api.ApprovalDecisionPayload;
import com.opsflow.approvals.api.PendingApprovalResponse;
import com.opsflow.approvals.api.RequestApprovalResponse;
import com.opsflow.approvals.domain.ApprovalDecision;
import com.opsflow.approvals.domain.ApprovalStatus;
import com.opsflow.approvals.domain.RequestApproval;
import com.opsflow.approvals.domain.WorkflowDefinition;
import com.opsflow.approvals.domain.WorkflowStage;
import com.opsflow.approvals.infrastructure.RequestApprovalRepository;
import com.opsflow.approvals.infrastructure.WorkflowDefinitionRepository;
import com.opsflow.approvals.infrastructure.WorkflowStageRepository;
import com.opsflow.audit.domain.AuditEvent;
import com.opsflow.audit.infrastructure.AuditEventRepository;
import com.opsflow.common.api.ApiException;
import com.opsflow.common.api.PagedResponse;
import com.opsflow.common.security.AccessPolicy;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
import com.opsflow.notifications.domain.OutboxEvent;
import com.opsflow.notifications.infrastructure.OutboxEventRepository;
import com.opsflow.organisation.domain.Department;
import com.opsflow.organisation.domain.RequestCategory;
import com.opsflow.organisation.infrastructure.DepartmentRepository;
import com.opsflow.requests.domain.RequestStatus;
import com.opsflow.requests.domain.ServiceRequest;
import com.opsflow.requests.infrastructure.ServiceRequestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ApprovalWorkflowService {

    private final WorkflowDefinitionRepository definitionRepository;
    private final WorkflowStageRepository stageRepository;
    private final RequestApprovalRepository approvalRepository;
    private final ServiceRequestRepository requestRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final AuditEventRepository auditEventRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final AccessPolicy accessPolicy;
    private final Clock clock;

    public ApprovalWorkflowService(
            WorkflowDefinitionRepository definitionRepository,
            WorkflowStageRepository stageRepository,
            RequestApprovalRepository approvalRepository,
            ServiceRequestRepository requestRepository,
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            AuditEventRepository auditEventRepository,
            OutboxEventRepository outboxEventRepository,
            AccessPolicy accessPolicy,
            Clock clock
    ) {
        this.definitionRepository = definitionRepository;
        this.stageRepository = stageRepository;
        this.approvalRepository = approvalRepository;
        this.requestRepository = requestRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.auditEventRepository = auditEventRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.accessPolicy = accessPolicy;
        this.clock = clock;
    }

    @Transactional
    public void initializeOnSubmit(ServiceRequest request, RequestCategory category, Instant now) {
        WorkflowDefinition definition = definitionRepository
                .findFirstByCategoryIdAndActiveTrueOrderByVersionDesc(category.getId())
                .orElse(null);

        if (definition == null) {
            if (!category.isRequiresApproval()) {
                request.submit(false, now);
                return;
            }
            UUID fallbackApprover = resolveApproverByRole("MANAGER", request);
            preventSelfApproval(request, fallbackApprover);
            request.submit(true, now);
            approvalRepository.save(new RequestApproval(
                    UUID.randomUUID(), request.getId(), 1, fallbackApprover, now));
            return;
        }

        List<WorkflowStage> stages = stageRepository
                .findAllByWorkflowDefinitionIdOrderByStageOrderAsc(definition.getId());
        if (stages.isEmpty()) {
            request.attachWorkflow(definition.getId(), definition.getVersion());
            request.submit(false, now);
            return;
        }

        request.attachWorkflow(definition.getId(), definition.getVersion());
        request.submit(true, now);

        for (WorkflowStage stage : stages) {
            UUID approverId = resolveStageApprover(stage, request);
            preventSelfApproval(request, approverId);
            approvalRepository.save(new RequestApproval(
                    UUID.randomUUID(), request.getId(), stage.getStageOrder(), approverId, now));
        }
    }

    @Transactional
    public RequestApprovalResponse decide(
            UUID requestId,
            UUID approvalId,
            ApprovalDecisionPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        ServiceRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "Service request not found.", "REQUEST_NOT_FOUND"));

        RequestApproval approval = approvalRepository.findById(approvalId)
                .filter(a -> a.getRequestId().equals(requestId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "Approval step not found.", "APPROVAL_NOT_FOUND"));

        if (approval.getStatus() != ApprovalStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Already Decided",
                    "This approval step has already been decided.", "APPROVAL_ALREADY_DECIDED");
        }

        if (request.getStatus() != RequestStatus.PENDING_APPROVAL) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid State",
                    "Request is not awaiting approval.", "INVALID_STATE_TRANSITION");
        }

        if (request.getRequesterId().equals(actor.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden",
                    "Requesters cannot approve or reject their own request.", "SELF_APPROVAL_FORBIDDEN");
        }

        if (!approval.getApproverId().equals(actor.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden",
                    "Only the assigned approver can decide this step.", "FORBIDDEN");
        }

        List<RequestApproval> allApprovals = approvalRepository.findAllByRequestIdOrderByStageOrderAsc(requestId);
        RequestApproval activeStep = allApprovals.stream()
                .filter(a -> a.getStatus() == ApprovalStatus.PENDING)
                .findFirst()
                .orElseThrow();

        if (!activeStep.getId().equals(approval.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Inactive Approval Step",
                    "Only the active approval stage can be decided.", "APPROVAL_STEP_NOT_ACTIVE");
        }

        Instant now = clock.instant();
        if (payload.decision() == ApprovalDecision.APPROVE) {
            approval.approve(payload.comment(), now);
            approvalRepository.saveAndFlush(approval);

            boolean anyPendingRemaining = allApprovals.stream()
                    .anyMatch(a -> !a.getId().equals(approval.getId()) && a.getStatus() == ApprovalStatus.PENDING);
            if (!anyPendingRemaining) {
                request.markApprovedFromWorkflow(now);
            }
        } else {
            approval.reject(payload.comment(), now);
            approvalRepository.saveAndFlush(approval);

            for (RequestApproval other : allApprovals) {
                if (!other.getId().equals(approval.getId()) && other.getStatus() == ApprovalStatus.PENDING) {
                    other.skip(now);
                    approvalRepository.save(other);
                }
            }
            request.markRejectedFromWorkflow(now);
        }

        requestRepository.saveAndFlush(request);

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "APPROVAL_DECIDED",
                "SERVICE_REQUEST",
                request.getId(),
                "Approval stage " + approval.getStageOrder() + " " + approval.getStatus()
                        + " for " + request.getRequestKey(),
                Map.of(
                        "approvalId", approval.getId().toString(),
                        "stageOrder", approval.getStageOrder(),
                        "decision", approval.getStatus().name(),
                        "requestStatus", request.getStatus().name()
                ),
                correlationId,
                now
        ));

        outboxEventRepository.save(new OutboxEvent(
                UUID.randomUUID(),
                "APPROVAL_DECIDED",
                "SERVICE_REQUEST",
                request.getId(),
                "APPROVAL_DECIDED:" + approval.getId(),
                Map.of(
                        "requestId", request.getId().toString(),
                        "requestKey", request.getRequestKey(),
                        "requesterId", request.getRequesterId().toString(),
                        "decision", approval.getStatus().name(),
                        "requestStatus", request.getStatus().name()
                ),
                now,
                now
        ));

        return RequestApprovalResponse.from(approval);
    }

    @Transactional(readOnly = true)
    public PagedResponse<PendingApprovalResponse> listPendingForActor(
            int page,
            int size,
            UserPrincipal actor
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<RequestApproval> pending = approvalRepository
                .findActivePendingForApprover(actor.id(), PageRequest.of(safePage, safeSize));

        Page<PendingApprovalResponse> mapped = pending.map(approval -> {
            ServiceRequest req = requestRepository.findById(approval.getRequestId()).orElseThrow();
            return new PendingApprovalResponse(
                    approval.getId(),
                    req.getId(),
                    req.getRequestKey(),
                    req.getTitle(),
                    req.getPriority(),
                    approval.getStageOrder(),
                    approval.getCreatedAt()
            );
        });
        return PagedResponse.from(mapped);
    }

    @Transactional(readOnly = true)
    public List<RequestApprovalResponse> listForRequest(UUID requestId, UserPrincipal actor) {
        ServiceRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "Service request not found.", "REQUEST_NOT_FOUND"));
        if (!accessPolicy.canViewRequest(actor, request)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden",
                    "You do not have permission to view approvals for this request.", "FORBIDDEN");
        }
        return approvalRepository.findAllByRequestIdOrderByStageOrderAsc(requestId).stream()
                .map(RequestApprovalResponse::from)
                .toList();
    }

    private UUID resolveStageApprover(WorkflowStage stage, ServiceRequest request) {
        if (stage.getApproverUserId() != null) {
            return userRepository.findById(stage.getApproverUserId())
                    .filter(User::isActive)
                    .map(User::getId)
                    .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                            "Approver Unavailable",
                            "Configured stage approver is inactive or missing.",
                            "APPROVER_RESOLUTION_FAILED"));
        }
        return resolveApproverByRole(stage.getApproverRole(), request);
    }

    private UUID resolveApproverByRole(String role, ServiceRequest request) {
        if ("MANAGER".equals(role) && request.getDepartmentId() != null) {
            UUID managerId = departmentRepository.findById(request.getDepartmentId())
                    .map(Department::getManagerUserId)
                    .orElse(null);
            if (managerId != null) {
                User manager = userRepository.findById(managerId).filter(User::isActive).orElse(null);
                if (manager != null) {
                    return manager.getId();
                }
            }
        }
        UserRole targetRole = "ADMIN".equals(role) ? UserRole.ADMIN : UserRole.MANAGER;
        return userRepository.findFirstByRoleAndActiveTrueOrderByCreatedAtAsc(targetRole)
                .or(() -> userRepository.findFirstByRoleAndActiveTrueOrderByCreatedAtAsc(UserRole.ADMIN))
                .map(User::getId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Approver Unavailable",
                        "No active approver could be resolved for this workflow.",
                        "APPROVER_RESOLUTION_FAILED"));
    }

    private void preventSelfApproval(ServiceRequest request, UUID approverId) {
        if (request.getRequesterId().equals(approverId)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Self-Approval Not Permitted",
                    "The resolved approver cannot be the same user as the requester.",
                    "SELF_APPROVAL_NOT_ALLOWED");
        }
    }
}
