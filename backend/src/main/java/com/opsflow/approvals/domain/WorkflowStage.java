package com.opsflow.approvals.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "workflow_stages")
public class WorkflowStage {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "workflow_definition_id", nullable = false, updatable = false)
    private UUID workflowDefinitionId;

    @Column(name = "stage_order", nullable = false)
    private int stageOrder;

    @Column(name = "approver_role", length = 32)
    private String approverRole;

    @Column(name = "approver_user_id")
    private UUID approverUserId;

    @Column(name = "required", nullable = false)
    private boolean required = true;

    protected WorkflowStage() {
    }

    public WorkflowStage(
            UUID id,
            UUID workflowDefinitionId,
            int stageOrder,
            String approverRole,
            UUID approverUserId,
            boolean required
    ) {
        this.id = id;
        this.workflowDefinitionId = workflowDefinitionId;
        this.stageOrder = stageOrder;
        this.approverRole = approverRole;
        this.approverUserId = approverUserId;
        this.required = required;
    }

    public UUID getId() {
        return id;
    }

    public UUID getWorkflowDefinitionId() {
        return workflowDefinitionId;
    }

    public int getStageOrder() {
        return stageOrder;
    }

    public String getApproverRole() {
        return approverRole;
    }

    public UUID getApproverUserId() {
        return approverUserId;
    }

    public boolean isRequired() {
        return required;
    }
}
