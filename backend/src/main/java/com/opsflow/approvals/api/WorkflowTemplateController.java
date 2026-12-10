package com.opsflow.approvals.api;

import com.opsflow.approvals.application.WorkflowTemplateService;
import com.opsflow.common.api.CorrelationIdFilter;
import com.opsflow.common.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workflows")
@PreAuthorize("hasRole('ADMIN')")
public class WorkflowTemplateController {

    private final WorkflowTemplateService workflowTemplateService;

    public WorkflowTemplateController(WorkflowTemplateService workflowTemplateService) {
        this.workflowTemplateService = workflowTemplateService;
    }

    @GetMapping
    public List<WorkflowTemplateResponse> listAll() {
        return workflowTemplateService.listAll();
    }

    @PostMapping
    public ResponseEntity<WorkflowTemplateResponse> create(
            @Valid @RequestBody CreateWorkflowTemplatePayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        Object attr = httpRequest.getAttribute(CorrelationIdFilter.REQUEST_ATTRIBUTE);
        String correlationId = attr instanceof String s ? s : null;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workflowTemplateService.create(payload, actor, correlationId));
    }
}
