package com.opsflow.requests.infrastructure;

import com.opsflow.requests.domain.CommentVisibility;
import com.opsflow.requests.domain.RequestComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RequestCommentRepository extends JpaRepository<RequestComment, UUID> {

    List<RequestComment> findAllByRequestIdOrderByCreatedAtAsc(UUID requestId);

    List<RequestComment> findAllByRequestIdAndVisibilityOrderByCreatedAtAsc(
            UUID requestId,
            CommentVisibility visibility
    );
}
