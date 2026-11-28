package com.opsflow.reporting.application;

import com.opsflow.common.api.ApiException;
import com.opsflow.common.security.AccessPolicy;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.reporting.api.AdminDashboardResponse;
import com.opsflow.reporting.api.AgentDashboardResponse;
import com.opsflow.reporting.api.ManagerDashboardResponse;
import com.opsflow.reporting.api.RequesterDashboardResponse;
import com.opsflow.reporting.infrastructure.ReportingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class ReportingService {

    private static final int WINDOW_DAYS = 30;
    private static final String SLA_DEFINITION =
            "Percentage of requests resolved within the last 30 days whose resolved_at <= sla_due_at.";

    private final ReportingRepository reportingRepository;
    private final AccessPolicy accessPolicy;
    private final Clock clock;

    public ReportingService(
            ReportingRepository reportingRepository,
            AccessPolicy accessPolicy,
            Clock clock
    ) {
        this.reportingRepository = reportingRepository;
        this.accessPolicy = accessPolicy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public RequesterDashboardResponse requesterDashboard(UserPrincipal actor) {
        Instant since = clock.instant().minus(Duration.ofDays(WINDOW_DAYS));
        return new RequesterDashboardResponse(
                reportingRepository.countRequesterOpen(actor.id()),
                reportingRepository.countRequesterWaiting(actor.id()),
                reportingRepository.countRequesterResolvedSince(actor.id(), since),
                WINDOW_DAYS
        );
    }

    @Transactional(readOnly = true)
    public AgentDashboardResponse agentDashboard(UserPrincipal actor) {
        Instant now = clock.instant();
        Instant since = now.minus(Duration.ofDays(WINDOW_DAYS));
        return new AgentDashboardResponse(
                reportingRepository.countAgentOpen(actor.id()),
                reportingRepository.countAgentOverdue(actor.id(), now),
                reportingRepository.countAgentResolvedSince(actor.id(), since),
                reportingRepository.countAgentOpenByPriority(actor.id()),
                WINDOW_DAYS
        );
    }

    @Transactional(readOnly = true)
    public ManagerDashboardResponse managerDashboard(UUID departmentId, UserPrincipal actor) {
        UUID effectiveDept = departmentId != null ? departmentId : actor.departmentId();
        if (effectiveDept == null) {
            return new ManagerDashboardResponse(null, 0, 0, 0, null, 0, SLA_DEFINITION, WINDOW_DAYS);
        }
        if (!accessPolicy.canManageDepartment(actor, effectiveDept)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden",
                    "You do not have permission to view metrics for this department.", "FORBIDDEN");
        }

        Instant now = clock.instant();
        Instant since = now.minus(Duration.ofDays(WINDOW_DAYS));
        ReportingRepository.SlaStats sla = reportingRepository.querySlaStats(effectiveDept, since);
        Double compliance = sla.totalResolved() > 0
                ? Math.round((sla.resolvedOnTime() * 1000.0) / sla.totalResolved()) / 10.0
                : null;

        return new ManagerDashboardResponse(
                effectiveDept,
                reportingRepository.countDepartmentOpen(effectiveDept),
                reportingRepository.countDepartmentPendingApprovals(effectiveDept),
                reportingRepository.countDepartmentOverdue(effectiveDept, now),
                compliance,
                sla.totalResolved(),
                SLA_DEFINITION,
                WINDOW_DAYS
        );
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse adminDashboard() {
        Instant since = clock.instant().minus(Duration.ofDays(WINDOW_DAYS));
        ReportingRepository.SlaStats sla = reportingRepository.querySlaStats(null, since);
        Double compliance = sla.totalResolved() > 0
                ? Math.round((sla.resolvedOnTime() * 1000.0) / sla.totalResolved()) / 10.0
                : null;

        return new AdminDashboardResponse(
                reportingRepository.countTotalCreatedSince(since),
                reportingRepository.countAllOpen(),
                reportingRepository.countAllByStatus(),
                reportingRepository.countAllByPriority(),
                sla.averageResolutionMinutes(),
                compliance,
                sla.totalResolved(),
                SLA_DEFINITION,
                WINDOW_DAYS
        );
    }
}
