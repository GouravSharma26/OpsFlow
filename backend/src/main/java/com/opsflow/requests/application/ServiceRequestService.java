package com.opsflow.requests.application;

import com.opsflow.approvals.application.ApprovalWorkflowService;
import com.opsflow.audit.domain.AuditEvent;
import com.opsflow.audit.infrastructure.AuditEventRepository;
import com.opsflow.common.api.ApiException;
import com.opsflow.common.api.PagedResponse;
import com.opsflow.common.ids.RequestKeyGenerator;
import com.opsflow.common.security.AccessPolicy;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
import com.opsflow.organisation.domain.RequestCategory;
import com.opsflow.organisation.infrastructure.DepartmentRepository;
import com.opsflow.organisation.infrastructure.RequestCategoryRepository;
import com.opsflow.requests.api.AddCommentPayload;
import com.opsflow.requests.api.AssignRequestPayload;
import com.opsflow.requests.api.CreateServiceRequestPayload;
import com.opsflow.requests.api.RequestCommentResponse;
import com.opsflow.requests.api.ServiceRequestResponse;
import com.opsflow.requests.api.TransitionRequestPayload;
import com.opsflow.requests.api.UpdateDraftPayload;
import com.opsflow.requests.domain.CommentVisibility;
import com.opsflow.requests.domain.RequestComment;
import com.opsflow.requests.domain.RequestPriority;
import com.opsflow.requests.domain.RequestStatus;
import com.opsflow.requests.domain.ServiceRequest;
import com.opsflow.requests.domain.TransitionAction;
import com.opsflow.requests.infrastructure.RequestCommentRepository;
import com.opsflow.requests.infrastructure.ServiceRequestRepository;
import com.opsflow.requests.infrastructure.ServiceRequestSpecifications;
import com.opsflow.sla.application.SlaService;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ServiceRequestService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt", "updatedAt", "priority", "status", "requestKey"
    );

    private final ServiceRequestRepository requestRepository;
    private final RequestCommentRepository commentRepository;
    private final RequestCategoryRepository categoryRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final AuditEventRepository auditEventRepository;
    private final ApprovalWorkflowService approvalWorkflowService;
    private final SlaService slaService;
    private final RequestKeyGenerator requestKeyGenerator;
    private final AccessPolicy accessPolicy;
    private final Clock clock;

    public ServiceRequestService(
            ServiceRequestRepository requestRepository,
            RequestCommentRepository commentRepository,
            RequestCategoryRepository categoryRepository,
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            AuditEventRepository auditEventRepository,
            ApprovalWorkflowService approvalWorkflowService,
            SlaService slaService,
            RequestKeyGenerator requestKeyGenerator,
            AccessPolicy accessPolicy,
            Clock clock
    ) {
        this.requestRepository = requestRepository;
        this.commentRepository = commentRepository;
        this.categoryRepository = categoryRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.auditEventRepository = auditEventRepository;
        this.approvalWorkflowService = approvalWorkflowService;
        this.slaService = slaService;
        this.requestKeyGenerator = requestKeyGenerator;
        this.accessPolicy = accessPolicy;
        this.clock = clock;
    }

    @Transactional
    public ServiceRequestResponse create(
            CreateServiceRequestPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        RequestCategory category = requireActiveCategory(payload.categoryId());
        UUID departmentId = payload.departmentId() != null ? payload.departmentId() : actor.departmentId();
        if (departmentId != null && !departmentRepository.existsById(departmentId)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Department",
                    "The specified department does not exist.", "INVALID_DEPARTMENT");
        }

        Instant now = clock.instant();
        String key = requestKeyGenerator.nextKey();
        ServiceRequest entity = new ServiceRequest(
                UUID.randomUUID(),
                key,
                payload.title().trim(),
                payload.description().trim(),
                category.getId(),
                payload.priority(),
                actor.id(),
                departmentId,
                now
        );

        ServiceRequest saved = requestRepository.saveAndFlush(entity);
        if (payload.submit()) {
            approvalWorkflowService.initializeOnSubmit(saved, category, now);
            slaService.assignDeadlineOnSubmit(saved, now);
            saved = requestRepository.saveAndFlush(saved);
        }
        recordAudit(actor.id(), "REQUEST_CREATED", saved.getId(),
                "Created service request " + saved.getRequestKey(),
                Map.of("status", saved.getStatus().name(), "priority", saved.getPriority().name()),
                correlationId, now);

        return ServiceRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ServiceRequestResponse> list(
            RequestStatus status,
            RequestPriority priority,
            UUID categoryId,
            UUID assigneeId,
            UUID departmentId,
            String search,
            int page,
            int size,
            String sortParam,
            UserPrincipal actor
    ) {
        Pageable pageable = buildPageable(page, size, sortParam);
        Specification<ServiceRequest> spec = ServiceRequestSpecifications.scopedToActor(actor)
                .and(ServiceRequestSpecifications.withFilters(
                        status, priority, categoryId, assigneeId, departmentId, search));

        Page<ServiceRequestResponse> result = requestRepository.findAll(spec, pageable)
                .map(ServiceRequestResponse::from);
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ServiceRequestResponse> listMyWorkQueue(
            int page,
            int size,
            String sortParam,
            UserPrincipal actor
    ) {
        Pageable pageable = buildPageable(page, size, sortParam);
        Specification<ServiceRequest> spec = ServiceRequestSpecifications.scopedToActor(actor)
                .and(ServiceRequestSpecifications.withFilters(null, null, null, actor.id(), null, null));
        return PagedResponse.from(requestRepository.findAll(spec, pageable).map(ServiceRequestResponse::from));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ServiceRequestResponse> listDepartmentWorkQueue(
            UUID departmentId,
            int page,
            int size,
            String sortParam,
            UserPrincipal actor
    ) {
        UUID effectiveDepartmentId = departmentId != null ? departmentId : actor.departmentId();
        if (effectiveDepartmentId == null && actor.role() != UserRole.ADMIN) {
            return new PagedResponse<>(List.of(), 0, Math.min(Math.max(size, 1), MAX_PAGE_SIZE), 0, 0);
        }
        if (effectiveDepartmentId != null && !accessPolicy.canManageDepartment(actor, effectiveDepartmentId)) {
            throw forbidden("You do not have access to this department queue.");
        }
        Pageable pageable = buildPageable(page, size, sortParam);
        Specification<ServiceRequest> spec = ServiceRequestSpecifications.scopedToActor(actor)
                .and(ServiceRequestSpecifications.withFilters(null, null, null, null, effectiveDepartmentId, null));
        return PagedResponse.from(requestRepository.findAll(spec, pageable).map(ServiceRequestResponse::from));
    }

    @Transactional(readOnly = true)
    public ServiceRequestResponse getById(UUID id, UserPrincipal actor) {
        ServiceRequest request = loadAndAuthorizeView(id, actor);
        return ServiceRequestResponse.from(request);
    }

    @Transactional
    public ServiceRequestResponse updateDraft(
            UUID id,
            UpdateDraftPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        ServiceRequest request = loadAndAuthorizeView(id, actor);
        if (!request.getRequesterId().equals(actor.id())) {
            throw forbidden("Only the request owner can edit a draft.");
        }
        verifyVersion(request, payload.expectedVersion());
        RequestCategory category = requireActiveCategory(payload.categoryId());

        Instant now = clock.instant();
        request.updateDraft(payload.title().trim(), payload.description().trim(), category.getId(), payload.priority(), now);
        ServiceRequest saved = requestRepository.saveAndFlush(request);

        recordAudit(actor.id(), "REQUEST_DRAFT_UPDATED", saved.getId(),
                "Updated draft " + saved.getRequestKey(), null, correlationId, now);
        return ServiceRequestResponse.from(saved);
    }

    @Transactional
    public ServiceRequestResponse submit(
            UUID id,
            Long expectedVersion,
            UserPrincipal actor,
            String correlationId
    ) {
        ServiceRequest request = loadAndAuthorizeView(id, actor);
        if (!request.getRequesterId().equals(actor.id())) {
            throw forbidden("Only the request owner can submit a draft.");
        }
        verifyVersion(request, expectedVersion);
        RequestCategory category = requireActiveCategory(request.getCategoryId());

        Instant now = clock.instant();
        approvalWorkflowService.initializeOnSubmit(request, category, now);
        slaService.assignDeadlineOnSubmit(request, now);
        ServiceRequest saved = requestRepository.saveAndFlush(request);

        recordAudit(actor.id(), "REQUEST_SUBMITTED", saved.getId(),
                "Submitted request " + saved.getRequestKey(),
                Map.of("status", saved.getStatus().name()),
                correlationId, now);
        return ServiceRequestResponse.from(saved);
    }

    @Transactional
    public ServiceRequestResponse assign(
            UUID id,
            AssignRequestPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        ServiceRequest request = loadAndAuthorizeView(id, actor);
        if (!canAssign(actor, request)) {
            throw forbidden("You are not authorized to assign this request.");
        }
        verifyVersion(request, payload.expectedVersion());

        User assignee = userRepository.findById(payload.assigneeId())
                .filter(User::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Assignee",
                        "Assignee must be an active user.", "INVALID_ASSIGNEE"));

        if (assignee.getRole() == UserRole.REQUESTER) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Assignee",
                    "A REQUESTER cannot be assigned to fulfil a request.", "INVALID_ASSIGNEE");
        }
        if (request.getDepartmentId() != null
                && assignee.getRole() != UserRole.ADMIN
                && !request.getDepartmentId().equals(assignee.getDepartmentId())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Assignee",
                    "Assignee does not belong to the request department.", "INVALID_ASSIGNEE");
        }

        Instant now = clock.instant();
        request.assign(assignee.getId(), now);
        ServiceRequest saved = requestRepository.saveAndFlush(request);

        recordAudit(actor.id(), "REQUEST_ASSIGNED", saved.getId(),
                "Assigned request " + saved.getRequestKey(),
                Map.of("assigneeId", assignee.getId().toString()),
                correlationId, now);
        return ServiceRequestResponse.from(saved);
    }

    @Transactional
    public ServiceRequestResponse transition(
            UUID id,
            TransitionRequestPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        ServiceRequest request = loadAndAuthorizeView(id, actor);
        verifyVersion(request, payload.expectedVersion());
        authorizeTransition(payload.action(), actor, request);

        Instant now = clock.instant();
        RequestStatus previousStatus = request.getStatus();
        switch (payload.action()) {
            case START_PROGRESS -> request.startProgress(now);
            case WAIT_FOR_REQUESTER -> request.waitForRequester(now);
            case RESUME_PROGRESS -> request.resumeProgress(now);
            case RESOLVE -> request.resolve(payload.resolutionSummary(), now);
            case CLOSE -> request.close(now);
            case REOPEN -> request.reopen(now);
            case CANCEL -> request.cancel(now);
        }

        ServiceRequest saved = requestRepository.saveAndFlush(request);
        recordAudit(actor.id(), "REQUEST_TRANSITIONED", saved.getId(),
                "Transitioned " + saved.getRequestKey() + " from " + previousStatus + " to " + saved.getStatus(),
                Map.of("from", previousStatus.name(), "to", saved.getStatus().name(), "action", payload.action().name()),
                correlationId, now);
        return ServiceRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<RequestCommentResponse> listComments(UUID requestId, UserPrincipal actor) {
        ServiceRequest request = loadAndAuthorizeView(requestId, actor);
        List<RequestComment> comments = accessPolicy.canViewInternalComments(actor, request)
                ? commentRepository.findAllByRequestIdOrderByCreatedAtAsc(request.getId())
                : commentRepository.findAllByRequestIdAndVisibilityOrderByCreatedAtAsc(
                        request.getId(), CommentVisibility.REQUESTER_VISIBLE);

        return comments.stream().map(RequestCommentResponse::from).toList();
    }

    @Transactional
    public RequestCommentResponse addComment(
            UUID requestId,
            AddCommentPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        ServiceRequest request = loadAndAuthorizeView(requestId, actor);
        if (payload.visibility() == CommentVisibility.INTERNAL
                && !accessPolicy.canViewInternalComments(actor, request)) {
            throw forbidden("Requesters cannot add internal work notes.");
        }

        Instant now = clock.instant();
        RequestComment comment = commentRepository.saveAndFlush(new RequestComment(
                UUID.randomUUID(),
                request.getId(),
                actor.id(),
                payload.body().trim(),
                payload.visibility(),
                now
        ));

        recordAudit(actor.id(), "REQUEST_COMMENT_ADDED", request.getId(),
                "Added " + payload.visibility().name() + " comment to " + request.getRequestKey(),
                Map.of("visibility", payload.visibility().name()),
                correlationId, now);
        return RequestCommentResponse.from(comment);
    }

    private ServiceRequest loadAndAuthorizeView(UUID id, UserPrincipal actor) {
        ServiceRequest request = requestRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "Service request not found.", "REQUEST_NOT_FOUND"));
        if (!accessPolicy.canViewRequest(actor, request)) {
            throw forbidden("You do not have permission to access this service request.");
        }
        return request;
    }

    private RequestCategory requireActiveCategory(UUID categoryId) {
        return categoryRepository.findById(categoryId)
                .filter(RequestCategory::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Category",
                        "The selected request category is invalid or inactive.", "INVALID_CATEGORY"));
    }

    private void verifyVersion(ServiceRequest request, Long expectedVersion) {
        if (expectedVersion != null && !expectedVersion.equals(request.getVersion())) {
            throw new OptimisticLockingFailureException("Expected version " + expectedVersion
                    + " does not match current version " + request.getVersion());
        }
    }

    private boolean canAssign(UserPrincipal actor, ServiceRequest request) {
        if (actor.role() == UserRole.ADMIN) {
            return true;
        }
        return actor.role() == UserRole.MANAGER
                && (request.getDepartmentId() == null || accessPolicy.canManageDepartment(actor, request.getDepartmentId()));
    }

    private void authorizeTransition(TransitionAction action, UserPrincipal actor, ServiceRequest request) {
        if (actor.role() == UserRole.ADMIN) {
            return;
        }
        boolean isOwner = actor.id().equals(request.getRequesterId());
        boolean isAssignee = actor.id().equals(request.getAssigneeId());
        boolean isDeptManager = actor.role() == UserRole.MANAGER
                && (request.getDepartmentId() == null || accessPolicy.canManageDepartment(actor, request.getDepartmentId()));

        boolean allowed = switch (action) {
            case START_PROGRESS -> isAssignee || isDeptManager;
            case WAIT_FOR_REQUESTER, RESOLVE -> isAssignee;
            case RESUME_PROGRESS -> isOwner || isAssignee;
            case CLOSE -> isOwner;
            case REOPEN -> (isOwner && request.getStatus() == RequestStatus.RESOLVED) || isDeptManager;
            case CANCEL -> isOwner || isDeptManager;
        };

        if (!allowed) {
            throw forbidden("You are not authorized to perform " + action + " on this request.");
        }
    }

    private Pageable buildPageable(int page, int size, String sortParam) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Sort sort = parseSort(sortParam);
        return PageRequest.of(safePage, safeSize, sort);
    }

    private Sort parseSort(String sortParam) {
        if (sortParam == null || sortParam.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        String[] parts = sortParam.split(",");
        String field = parts[0].trim();
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Sort Field",
                    "Sort field '" + field + "' is not allow-listed.", "INVALID_SORT_FIELD");
        }
        Sort.Direction direction = (parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim()))
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(direction, field);
    }

    private void recordAudit(
            UUID actorId,
            String action,
            UUID entityId,
            String summary,
            Map<String, Object> changes,
            String correlationId,
            Instant now
    ) {
        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actorId,
                action,
                "SERVICE_REQUEST",
                entityId,
                summary,
                changes,
                correlationId,
                now
        ));
    }

    private static ApiException forbidden(String detail) {
        return new ApiException(HttpStatus.FORBIDDEN, "Forbidden", detail, "FORBIDDEN");
    }
}
