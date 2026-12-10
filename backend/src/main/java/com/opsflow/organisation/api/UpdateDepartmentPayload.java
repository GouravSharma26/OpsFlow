package com.opsflow.organisation.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateDepartmentPayload(
        @NotBlank(message = "Name is required")
        @Size(max = 120)
        String name,

        UUID managerUserId,

        boolean active
) {
}
