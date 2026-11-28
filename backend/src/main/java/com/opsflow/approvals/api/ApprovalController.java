package com.opsflow.approvals.api;

import com.opsflow.approvals.application.ApprovalWorkflowService;
import com.opsflow.common.api.CorrelationIdFilter;
import com.opsflow.common.api.PagedResponse;
import com.opsflow.common.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ApprovalController {

    private final ApprovalWorkflowService approvalService;

    public ApprovalController(ApprovalWorkflowService approvalService) {
        this.approvalService = approvalService;
    }

    @GetMapping("/approvals/pending")
    public PagedResponse<PendingApprovalResponse> listPending(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return approvalService.listPendingForActor(page, size, actor);
    }

    @GetMapping("/requests/{id}/approvals")
    public List<RequestApprovalResponse> listForRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return approvalService.listForRequest(id, actor);
    }

    @PostMapping("/requests/{id}/approvals/{approvalId}/decision")
    public RequestApprovalResponse decide(
            @PathVariable UUID id,
            @PathVariable UUID approvalId,
            @Valid @RequestBody ApprovalDecisionPayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        Object attr = httpRequest.getAttribute(CorrelationIdFilter.REQUEST_ATTRIBUTE);
        String correlationId = attr instanceof String s ? s : null;
        return approvalService.decide(id, approvalId, payload, actor, correlationId);
    }
}
