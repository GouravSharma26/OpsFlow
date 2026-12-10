package com.opsflow.organisation.api;

import com.opsflow.common.api.CorrelationIdFilter;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.organisation.application.OrganisationAdminService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final OrganisationAdminService orgService;

    public DepartmentController(OrganisationAdminService orgService) {
        this.orgService = orgService;
    }

    @GetMapping
    public List<DepartmentResponse> list(@AuthenticationPrincipal UserPrincipal actor) {
        return orgService.listDepartments(actor);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> create(
            @Valid @RequestBody CreateDepartmentPayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orgService.createDepartment(payload, actor, correlationId(httpRequest)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public DepartmentResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDepartmentPayload payload,
            @AuthenticationPrincipal UserPrincipal actor,
            HttpServletRequest httpRequest
    ) {
        return orgService.updateDepartment(id, payload, actor, correlationId(httpRequest));
    }

    private static String correlationId(HttpServletRequest request) {
        Object attr = request.getAttribute(CorrelationIdFilter.REQUEST_ATTRIBUTE);
        return attr instanceof String s ? s : null;
    }
}
