package com.opsflow.reporting.api;

import java.util.Map;

public record AdminDashboardResponse(
        long totalRequestsLast30Days,
        long openRequestsCount,
        Map<String, Long> statusBreakdown,
        Map<String, Long> priorityBreakdown,
        Double averageResolutionMinutes,
        Double slaCompliancePercent,
        long slaComplianceDenominator,
        String slaComplianceDefinition,
        int windowDays
) {
}
