package com.opsflow.requests.api;

import com.opsflow.requests.domain.RequestPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateServiceRequestPayload(
        @NotBlank(message = "Title is required")
        @Size(max = 160, message = "Title must not exceed 160 characters")
        String title,

        @NotBlank(message = "Description is required")
        String description,

        @NotNull(message = "Category is required")
        UUID categoryId,

        @NotNull(message = "Priority is required")
        RequestPriority priority,

        UUID departmentId,

        boolean submit
) {
}
