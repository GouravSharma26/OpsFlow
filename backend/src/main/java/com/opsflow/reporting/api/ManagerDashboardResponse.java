package com.opsflow.reporting.api;

import java.util.UUID;

public record ManagerDashboardResponse(
        UUID departmentId,
        long departmentOpenCount,
        long pendingApprovalCount,
        long overdueCount,
        Double slaCompliancePercent,
        long slaComplianceDenominator,
        String slaComplianceDefinition,
        int windowDays
) {
}
