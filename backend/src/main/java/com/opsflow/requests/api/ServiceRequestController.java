package com.opsflow.requests.api;

import com.opsflow.common.api.CorrelationIdFilter;
import com.opsflow.common.api.PagedResponse;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.requests.application.ServiceRequestService;
import com.opsflow.requests.domain.RequestPriority;
import com.opsflow.requests.domain.RequestStatus;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/requests")
public class ServiceRequestController {

    private final ServiceRequestService requestService;

    public ServiceRequestController(ServiceRequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    public PagedResponse<ServiceRequestResponse> list(
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) RequestPriority priority,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) UUID assigneeId,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return requestService.list(
                status, priority, categoryId, assigneeId, departmentId, search, page, size, sort, actor);
    }

    @PostMapping
    public ResponseEntity<ServiceRequestResponse> create(
            @Valid @RequestBody CreateServiceRequestPayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        ServiceRequestResponse created = requestService.create(payload, actor, correlationId(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ServiceRequestResponse getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return requestService.getById(id, actor);
    }

    @PatchMapping("/{id}")
    public ServiceRequestResponse updateDraft(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDraftPayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        return requestService.updateDraft(id, payload, actor, correlationId(httpRequest));
    }

    @PostMapping("/{id}/submit")
    public ServiceRequestResponse submit(
            @PathVariable UUID id,
            @RequestBody(required = false) SubmitRequestPayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        Long expectedVersion = payload != null ? payload.expectedVersion() : null;
        return requestService.submit(id, expectedVersion, actor, correlationId(httpRequest));
    }

    @PostMapping("/{id}/assign")
    public ServiceRequestResponse assign(
            @PathVariable UUID id,
            @Valid @RequestBody AssignRequestPayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        return requestService.assign(id, payload, actor, correlationId(httpRequest));
    }

    @PostMapping("/{id}/transition")
    public ServiceRequestResponse transition(
            @PathVariable UUID id,
            @Valid @RequestBody TransitionRequestPayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        return requestService.transition(id, payload, actor, correlationId(httpRequest));
    }

    @GetMapping("/{id}/comments")
    public List<RequestCommentResponse> listComments(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return requestService.listComments(id, actor);
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<RequestCommentResponse> addComment(
            @PathVariable UUID id,
            @Valid @RequestBody AddCommentPayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        RequestCommentResponse created = requestService.addComment(id, payload, actor, correlationId(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    private static String correlationId(HttpServletRequest request) {
        Object attr = request.getAttribute(CorrelationIdFilter.REQUEST_ATTRIBUTE);
        return attr instanceof String s ? s : null;
    }
}
