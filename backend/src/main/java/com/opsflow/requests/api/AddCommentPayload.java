package com.opsflow.requests.api;

import com.opsflow.requests.domain.CommentVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AddCommentPayload(
        @NotBlank(message = "Comment body is required")
        String body,

        @NotNull(message = "Visibility is required")
        CommentVisibility visibility
) {
}
