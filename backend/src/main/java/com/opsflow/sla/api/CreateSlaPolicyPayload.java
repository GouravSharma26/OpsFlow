package com.opsflow.sla.api;

import com.opsflow.requests.domain.RequestPriority;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateSlaPolicyPayload(
        @NotBlank(message = "Name is required")
        @Size(max = 120)
        String name,

        @NotNull(message = "Priority is required")
        RequestPriority priority,

        @Min(value = 1, message = "targetResolutionMinutes must be at least 1")
        int targetResolutionMinutes,

        @Min(value = 1, message = "escalateAfterMinutes must be at least 1")
        Integer escalateAfterMinutes
) {
}
