package com.opsflow.reporting.api;

public record RequesterDashboardResponse(
        long openCount,
        long waitingForMeCount,
        long resolvedLast30DaysCount,
        int windowDays
) {
}
