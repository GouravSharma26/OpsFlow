package com.opsflow.audit.api;

import com.opsflow.audit.domain.AuditEvent;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditEventDetailResponse(
        UUID id,
        UUID actorId,
        String action,
        String entityType,
        UUID entityId,
        String summary,
        Map<String, Object> changes,
        String correlationId,
        Instant createdAt
) {
    public static AuditEventDetailResponse from(AuditEvent event) {
        return new AuditEventDetailResponse(
                event.getId(),
                event.getActorId(),
                event.getAction(),
                event.getEntityType(),
                event.getEntityId(),
                event.getSummary(),
                event.getChanges(),
                event.getCorrelationId(),
                event.getCreatedAt()
        );
    }
}
