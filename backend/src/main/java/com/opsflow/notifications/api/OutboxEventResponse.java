package com.opsflow.notifications.api;

import com.opsflow.notifications.domain.OutboxEvent;
import com.opsflow.notifications.domain.OutboxStatus;

import java.time.Instant;
import java.util.UUID;

public record OutboxEventResponse(
        UUID id,
        String eventType,
        String aggregateType,
        UUID aggregateId,
        OutboxStatus status,
        int attemptCount,
        String lastErrorCode,
        Instant availableAt,
        Instant createdAt,
        Instant processedAt
) {
    public static OutboxEventResponse from(OutboxEvent event) {
        return new OutboxEventResponse(
                event.getId(),
                event.getEventType(),
                event.getAggregateType(),
                event.getAggregateId(),
                event.getStatus(),
                event.getAttemptCount(),
                event.getLastErrorCode(),
                event.getAvailableAt(),
                event.getCreatedAt(),
                event.getProcessedAt()
        );
    }
}
