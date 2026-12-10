package com.opsflow.organisation.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryPayload(
        @NotBlank(message = "Code is required")
        @Size(max = 50)
        String code,

        @NotBlank(message = "Name is required")
        @Size(max = 120)
        String name,

        String description,

        boolean active,

        boolean requiresApproval
) {
}
