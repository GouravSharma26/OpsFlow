package com.opsflow.approvals.api;

import com.opsflow.requests.domain.RequestPriority;

import java.time.Instant;
import java.util.UUID;

public record PendingApprovalResponse(
        UUID approvalId,
        UUID requestId,
        String requestKey,
        String requestTitle,
        RequestPriority priority,
        int stageOrder,
        Instant createdAt
) {
}
