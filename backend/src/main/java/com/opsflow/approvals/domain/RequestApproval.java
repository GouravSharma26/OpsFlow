package com.opsflow.approvals.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "request_approvals")
public class RequestApproval {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "request_id", nullable = false, updatable = false)
    private UUID requestId;

    @Column(name = "stage_order", nullable = false, updatable = false)
    private int stageOrder;

    @Column(name = "approver_id", nullable = false, updatable = false)
    private UUID approverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ApprovalStatus status;

    @Column(name = "decision_comment", columnDefinition = "TEXT")
    private String decisionComment;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RequestApproval() {
    }

    public RequestApproval(
            UUID id,
            UUID requestId,
            int stageOrder,
            UUID approverId,
            Instant createdAt
    ) {
        this.id = id;
        this.requestId = requestId;
        this.stageOrder = stageOrder;
        this.approverId = approverId;
        this.status = ApprovalStatus.PENDING;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public int getStageOrder() {
        return stageOrder;
    }

    public UUID getApproverId() {
        return approverId;
    }

    public ApprovalStatus getStatus() {
        return status;
    }

    public String getDecisionComment() {
        return decisionComment;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void approve(String comment, Instant now) {
        this.status = ApprovalStatus.APPROVED;
        this.decisionComment = comment != null && !comment.isBlank() ? comment.trim() : null;
        this.decidedAt = now;
    }

    public void reject(String comment, Instant now) {
        this.status = ApprovalStatus.REJECTED;
        this.decisionComment = comment != null && !comment.isBlank() ? comment.trim() : null;
        this.decidedAt = now;
    }

    public void skip(Instant now) {
        if (this.status == ApprovalStatus.PENDING) {
            this.status = ApprovalStatus.SKIPPED;
            this.decidedAt = now;
        }
    }
}
