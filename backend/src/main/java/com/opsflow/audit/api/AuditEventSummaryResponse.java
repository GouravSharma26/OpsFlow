package com.opsflow.audit.api;

import com.opsflow.audit.domain.AuditEvent;

import java.time.Instant;
import java.util.UUID;

public record AuditEventSummaryResponse(
        UUID id,
        UUID actorId,
        String action,
        String entityType,
        UUID entityId,
        String summary,
        String correlationId,
        Instant createdAt
) {
    public static AuditEventSummaryResponse from(AuditEvent event) {
        return new AuditEventSummaryResponse(
                event.getId(),
                event.getActorId(),
                event.getAction(),
                event.getEntityType(),
                event.getEntityId(),
                event.getSummary(),
                event.getCorrelationId(),
                event.getCreatedAt()
        );
    }
}
