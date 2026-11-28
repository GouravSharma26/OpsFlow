package com.opsflow.sla.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSlaPolicyPayload(
        @NotBlank(message = "Name is required")
        @Size(max = 120)
        String name,

        @Min(value = 1, message = "targetResolutionMinutes must be at least 1")
        int targetResolutionMinutes,

        @Min(value = 1, message = "escalateAfterMinutes must be at least 1")
        Integer escalateAfterMinutes,

        boolean active
) {
}
