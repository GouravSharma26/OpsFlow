package com.opsflow.notifications.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "event_type", nullable = false, updatable = false, length = 64)
    private String eventType;

    @Column(name = "aggregate_type", nullable = false, updatable = false, length = 64)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false, updatable = false)
    private UUID aggregateId;

    @Column(name = "deduplication_key", nullable = false, unique = true, updatable = false, length = 255)
    private String deduplicationKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb", updatable = false)
    private Map<String, Object> payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private OutboxStatus status;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "available_at", nullable = false)
    private Instant availableAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "last_error_code", length = 128)
    private String lastErrorCode;

    protected OutboxEvent() {
    }

    public OutboxEvent(
            UUID id,
            String eventType,
            String aggregateType,
            UUID aggregateId,
            String deduplicationKey,
            Map<String, Object> payload,
            Instant availableAt,
            Instant now
    ) {
        this.id = id;
        this.eventType = eventType;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.deduplicationKey = deduplicationKey;
        this.payload = payload;
        this.status = OutboxStatus.PENDING;
        this.attemptCount = 0;
        this.availableAt = availableAt;
        this.createdAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public UUID getAggregateId() {
        return aggregateId;
    }

    public String getDeduplicationKey() {
        return deduplicationKey;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public Instant getAvailableAt() {
        return availableAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public String getLastErrorCode() {
        return lastErrorCode;
    }

    public void markProcessing() {
        this.status = OutboxStatus.PROCESSING;
    }

    public void markDelivered(Instant now) {
        this.status = OutboxStatus.DELIVERED;
        this.processedAt = now;
        this.lastErrorCode = null;
    }

    public void recordFailure(String errorCode, Instant nextAvailableAt, Instant now, int maxAttempts) {
        this.attemptCount += 1;
        this.lastErrorCode = errorCode;
        if (this.attemptCount >= maxAttempts) {
            this.status = OutboxStatus.FAILED;
            this.processedAt = now;
        } else {
            this.status = OutboxStatus.PENDING;
            this.availableAt = nextAvailableAt;
        }
    }
}
