package com.opsflow.requests.api;

import com.opsflow.requests.domain.TransitionAction;
import jakarta.validation.constraints.NotNull;

public record TransitionRequestPayload(
        @NotNull(message = "action is required")
        TransitionAction action,

        String resolutionSummary,

        @NotNull(message = "expectedVersion is required")
        Long expectedVersion
) {
}
