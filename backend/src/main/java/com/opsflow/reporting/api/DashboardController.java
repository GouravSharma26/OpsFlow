package com.opsflow.reporting.api;

import com.opsflow.common.security.UserPrincipal;
import com.opsflow.reporting.application.ReportingService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final ReportingService reportingService;

    public DashboardController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/requester")
    public RequesterDashboardResponse requester(@AuthenticationPrincipal UserPrincipal actor) {
        return reportingService.requesterDashboard(actor);
    }

    @GetMapping("/agent")
    @PreAuthorize("hasAnyRole('AGENT', 'MANAGER', 'ADMIN')")
    public AgentDashboardResponse agent(@AuthenticationPrincipal UserPrincipal actor) {
        return reportingService.agentDashboard(actor);
    }

    @GetMapping("/manager")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ManagerDashboardResponse manager(
            @RequestParam(required = false) UUID departmentId,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return reportingService.managerDashboard(departmentId, actor);
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminDashboardResponse admin() {
        return reportingService.adminDashboard();
    }
}
