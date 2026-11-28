package com.opsflow.sla.domain;

import com.opsflow.requests.domain.RequestPriority;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sla_policies")
public class SlaPolicy {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private RequestPriority priority;

    @Column(name = "target_resolution_minutes", nullable = false)
    private int targetResolutionMinutes;

    @Column(name = "escalate_after_minutes")
    private Integer escalateAfterMinutes;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SlaPolicy() {
    }

    public SlaPolicy(
            UUID id,
            String name,
            RequestPriority priority,
            int targetResolutionMinutes,
            Integer escalateAfterMinutes,
            boolean active,
            Instant now
    ) {
        this.id = id;
        this.name = name;
        this.priority = priority;
        this.targetResolutionMinutes = targetResolutionMinutes;
        this.escalateAfterMinutes = escalateAfterMinutes;
        this.active = active;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public RequestPriority getPriority() {
        return priority;
    }

    public int getTargetResolutionMinutes() {
        return targetResolutionMinutes;
    }

    public Integer getEscalateAfterMinutes() {
        return escalateAfterMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void update(String name, int targetResolutionMinutes, Integer escalateAfterMinutes, boolean active, Instant now) {
        this.name = name;
        this.targetResolutionMinutes = targetResolutionMinutes;
        this.escalateAfterMinutes = escalateAfterMinutes;
        this.active = active;
        this.updatedAt = now;
    }
}
