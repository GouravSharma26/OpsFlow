package com.opsflow.requests.api;

import com.opsflow.requests.domain.RequestPriority;
import com.opsflow.requests.domain.RequestStatus;
import com.opsflow.requests.domain.ServiceRequest;

import java.time.Instant;
import java.util.UUID;

public record ServiceRequestResponse(
        UUID id,
        String requestKey,
        String title,
        String description,
        UUID categoryId,
        RequestPriority priority,
        RequestStatus status,
        UUID requesterId,
        UUID assigneeId,
        UUID departmentId,
        Instant slaDueAt,
        Instant resolvedAt,
        Instant closedAt,
        String resolutionSummary,
        Long version,
        Instant createdAt,
        Instant updatedAt
) {
    public static ServiceRequestResponse from(ServiceRequest request) {
        return new ServiceRequestResponse(
                request.getId(),
                request.getRequestKey(),
                request.getTitle(),
                request.getDescription(),
                request.getCategoryId(),
                request.getPriority(),
                request.getStatus(),
                request.getRequesterId(),
                request.getAssigneeId(),
                request.getDepartmentId(),
                request.getSlaDueAt(),
                request.getResolvedAt(),
                request.getClosedAt(),
                request.getResolutionSummary(),
                request.getVersion(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
