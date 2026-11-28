package com.opsflow.approvals.api;

import com.opsflow.approvals.domain.ApprovalDecision;
import jakarta.validation.constraints.NotNull;

public record ApprovalDecisionPayload(
        @NotNull(message = "Decision is required")
        ApprovalDecision decision,

        String comment
) {
}
