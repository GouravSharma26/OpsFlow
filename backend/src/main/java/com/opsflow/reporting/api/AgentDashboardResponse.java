package com.opsflow.reporting.api;

import java.util.Map;

public record AgentDashboardResponse(
        long assignedOpenCount,
        long overdueAssignedCount,
        long resolvedLast30DaysCount,
        Map<String, Long> openPriorityBreakdown,
        int windowDays
) {
}
