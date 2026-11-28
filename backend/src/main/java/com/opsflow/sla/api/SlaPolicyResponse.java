package com.opsflow.sla.api;

import com.opsflow.requests.domain.RequestPriority;
import com.opsflow.sla.domain.SlaPolicy;

import java.time.Instant;
import java.util.UUID;

public record SlaPolicyResponse(
        UUID id,
        String name,
        RequestPriority priority,
        int targetResolutionMinutes,
        Integer escalateAfterMinutes,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static SlaPolicyResponse from(SlaPolicy policy) {
        return new SlaPolicyResponse(
                policy.getId(),
                policy.getName(),
                policy.getPriority(),
                policy.getTargetResolutionMinutes(),
                policy.getEscalateAfterMinutes(),
                policy.isActive(),
                policy.getCreatedAt(),
                policy.getUpdatedAt()
        );
    }
}
