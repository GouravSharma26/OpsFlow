package com.opsflow.identity.api;

import com.opsflow.identity.domain.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateUserPayload(
        @NotBlank(message = "Display name is required")
        @Size(max = 120, message = "Display name must not exceed 120 characters")
        String displayName,

        @NotNull(message = "Role is required")
        UserRole role,

        UUID departmentId,

        boolean active
) {
}
