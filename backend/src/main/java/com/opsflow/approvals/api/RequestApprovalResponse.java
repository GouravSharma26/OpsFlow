package com.opsflow.approvals.api;

import com.opsflow.approvals.domain.ApprovalStatus;
import com.opsflow.approvals.domain.RequestApproval;

import java.time.Instant;
import java.util.UUID;

public record RequestApprovalResponse(
        UUID id,
        UUID requestId,
        int stageOrder,
        UUID approverId,
        ApprovalStatus status,
        String decisionComment,
        Instant decidedAt,
        Instant createdAt
) {
    public static RequestApprovalResponse from(RequestApproval approval) {
        return new RequestApprovalResponse(
                approval.getId(),
                approval.getRequestId(),
                approval.getStageOrder(),
                approval.getApproverId(),
                approval.getStatus(),
                approval.getDecisionComment(),
                approval.getDecidedAt(),
                approval.getCreatedAt()
        );
    }
}
