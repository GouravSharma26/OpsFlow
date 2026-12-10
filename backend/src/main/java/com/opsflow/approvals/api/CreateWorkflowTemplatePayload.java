package com.opsflow.approvals.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateWorkflowTemplatePayload(
        @NotBlank(message = "Name is required")
        @Size(max = 120)
        String name,

        UUID categoryId,

        boolean active,

        @NotEmpty(message = "At least one stage is required")
        @Valid
        List<StagePayload> stages
) {
    public record StagePayload(
            String approverRole,
            UUID approverUserId,
            boolean required
    ) {
    }
}
