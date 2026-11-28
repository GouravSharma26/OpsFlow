package com.opsflow.requests.api;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignRequestPayload(
        @NotNull(message = "assigneeId is required")
        UUID assigneeId,

        @NotNull(message = "expectedVersion is required")
        Long expectedVersion
) {
}
