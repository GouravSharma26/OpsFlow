package com.opsflow.requests.api;

import com.opsflow.requests.domain.CommentVisibility;
import com.opsflow.requests.domain.RequestComment;

import java.time.Instant;
import java.util.UUID;

public record RequestCommentResponse(
        UUID id,
        UUID requestId,
        UUID authorId,
        String body,
        CommentVisibility visibility,
        Instant createdAt
) {
    public static RequestCommentResponse from(RequestComment comment) {
        return new RequestCommentResponse(
                comment.getId(),
                comment.getRequestId(),
                comment.getAuthorId(),
                comment.getBody(),
                comment.getVisibility(),
                comment.getCreatedAt()
        );
    }
}
