package com.opsflow.requests.domain;

import com.opsflow.common.api.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "service_requests")
public class ServiceRequest {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "request_key", nullable = false, unique = true, updatable = false, length = 32)
    private String requestKey;

    @Column(name = "title", nullable = false, length = 160)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private RequestPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private RequestStatus status;

    @Column(name = "requester_id", nullable = false, updatable = false)
    private UUID requesterId;

    @Column(name = "assignee_id")
    private UUID assigneeId;

    @Column(name = "department_id")
    private UUID departmentId;

    @Column(name = "workflow_definition_id")
    private UUID workflowDefinitionId;

    @Column(name = "workflow_version")
    private Integer workflowVersion;

    @Column(name = "sla_due_at")
    private Instant slaDueAt;

    @Column(name = "sla_escalated_at")
    private Instant slaEscalatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "resolution_summary", columnDefinition = "TEXT")
    private String resolutionSummary;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ServiceRequest() {
    }

    public ServiceRequest(
            UUID id,
            String requestKey,
            String title,
            String description,
            UUID categoryId,
            RequestPriority priority,
            UUID requesterId,
            UUID departmentId,
            Instant now
    ) {
        this.id = id;
        this.requestKey = requestKey;
        this.title = title;
        this.description = description;
        this.categoryId = categoryId;
        this.priority = priority;
        this.status = RequestStatus.DRAFT;
        this.requesterId = requesterId;
        this.departmentId = departmentId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getRequestKey() {
        return requestKey;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public RequestPriority getPriority() {
        return priority;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public UUID getRequesterId() {
        return requesterId;
    }

    public UUID getAssigneeId() {
        return assigneeId;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public UUID getWorkflowDefinitionId() {
        return workflowDefinitionId;
    }

    public Integer getWorkflowVersion() {
        return workflowVersion;
    }

    public Instant getSlaDueAt() {
        return slaDueAt;
    }

    public Instant getSlaEscalatedAt() {
        return slaEscalatedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public String getResolutionSummary() {
        return resolutionSummary;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateDraft(String title, String description, UUID categoryId, RequestPriority priority, Instant now) {
        requireStatus(Set.of(RequestStatus.DRAFT), "Only draft requests can be edited.");
        this.title = title;
        this.description = description;
        this.categoryId = categoryId;
        this.priority = priority;
        this.updatedAt = now;
    }

    public void submit(boolean requiresApproval, Instant now) {
        requireStatus(Set.of(RequestStatus.DRAFT), "Only draft requests can be submitted.");
        this.status = requiresApproval ? RequestStatus.PENDING_APPROVAL : RequestStatus.APPROVED;
        this.updatedAt = now;
    }

    public void attachWorkflow(UUID workflowDefinitionId, int workflowVersion) {
        this.workflowDefinitionId = workflowDefinitionId;
        this.workflowVersion = workflowVersion;
    }

    public void assignSlaDueAt(Instant slaDueAt) {
        this.slaDueAt = slaDueAt;
    }

    public void markSlaEscalated(Instant escalatedAt) {
        if (this.slaEscalatedAt == null) {
            this.slaEscalatedAt = escalatedAt;
            this.updatedAt = escalatedAt;
        }
    }

    public void markApprovedFromWorkflow(Instant now) {
        requireStatus(Set.of(RequestStatus.PENDING_APPROVAL),
                "Request must be PENDING_APPROVAL to complete approval.");
        this.status = RequestStatus.APPROVED;
        this.updatedAt = now;
    }

    public void markRejectedFromWorkflow(Instant now) {
        requireStatus(Set.of(RequestStatus.PENDING_APPROVAL),
                "Request must be PENDING_APPROVAL to be rejected.");
        this.status = RequestStatus.REJECTED;
        this.updatedAt = now;
    }

    public void assign(UUID assigneeId, Instant now) {
        if (this.status == RequestStatus.DRAFT
                || this.status == RequestStatus.CLOSED
                || this.status == RequestStatus.REJECTED
                || this.status == RequestStatus.CANCELLED) {
            throw invalidTransition("Cannot assign a request in status " + this.status + ".");
        }
        this.assigneeId = assigneeId;
        this.updatedAt = now;
    }

    public void startProgress(Instant now) {
        requireStatus(Set.of(RequestStatus.APPROVED, RequestStatus.REOPENED),
                "Request must be APPROVED or REOPENED to start progress.");
        this.status = RequestStatus.IN_PROGRESS;
        this.updatedAt = now;
    }

    public void waitForRequester(Instant now) {
        requireStatus(Set.of(RequestStatus.IN_PROGRESS),
                "Request must be IN_PROGRESS to wait for requester.");
        this.status = RequestStatus.WAITING_FOR_REQUESTER;
        this.updatedAt = now;
    }

    public void resumeProgress(Instant now) {
        requireStatus(Set.of(RequestStatus.WAITING_FOR_REQUESTER),
                "Request must be WAITING_FOR_REQUESTER to resume progress.");
        this.status = RequestStatus.IN_PROGRESS;
        this.updatedAt = now;
    }

    public void resolve(String summary, Instant now) {
        requireStatus(Set.of(RequestStatus.IN_PROGRESS),
                "Request must be IN_PROGRESS to be resolved.");
        if (summary == null || summary.isBlank()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Resolution Summary Required",
                    "A non-empty resolution summary is required to resolve a request.",
                    "RESOLUTION_SUMMARY_REQUIRED"
            );
        }
        this.resolutionSummary = summary.trim();
        this.resolvedAt = now;
        this.status = RequestStatus.RESOLVED;
        this.updatedAt = now;
    }

    public void close(Instant now) {
        requireStatus(Set.of(RequestStatus.RESOLVED),
                "Only RESOLVED requests can be closed.");
        this.closedAt = now;
        this.status = RequestStatus.CLOSED;
        this.updatedAt = now;
    }

    public void reopen(Instant now) {
        requireStatus(Set.of(RequestStatus.RESOLVED, RequestStatus.CLOSED),
                "Only RESOLVED or CLOSED requests can be reopened.");
        this.status = RequestStatus.REOPENED;
        this.resolvedAt = null;
        this.closedAt = null;
        this.updatedAt = now;
    }

    public void cancel(Instant now) {
        requireStatus(Set.of(RequestStatus.DRAFT, RequestStatus.APPROVED),
                "Only DRAFT or APPROVED requests can be cancelled.");
        this.status = RequestStatus.CANCELLED;
        this.updatedAt = now;
    }

    private void requireStatus(Set<RequestStatus> allowed, String message) {
        if (!allowed.contains(this.status)) {
            throw invalidTransition(message + " Current status: " + this.status + ".");
        }
    }

    private static ApiException invalidTransition(String detail) {
        return new ApiException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Invalid State Transition",
                detail,
                "INVALID_STATE_TRANSITION"
        );
    }
}
