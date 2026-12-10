package com.opsflow.approvals.api;

import com.opsflow.approvals.domain.WorkflowDefinition;
import com.opsflow.approvals.domain.WorkflowStage;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WorkflowTemplateResponse(
        UUID id,
        String name,
        UUID categoryId,
        int version,
        boolean active,
        Instant createdAt,
        List<StageDto> stages
) {
    public record StageDto(UUID id, int stageOrder, String approverRole, UUID approverUserId, boolean required) {
        public static StageDto from(WorkflowStage stage) {
            return new StageDto(
                    stage.getId(),
                    stage.getStageOrder(),
                    stage.getApproverRole(),
                    stage.getApproverUserId(),
                    stage.isRequired()
            );
        }
    }

    public static WorkflowTemplateResponse from(WorkflowDefinition def, List<WorkflowStage> stages) {
        return new WorkflowTemplateResponse(
                def.getId(),
                def.getName(),
                def.getCategoryId(),
                def.getVersion(),
                def.isActive(),
                def.getCreatedAt(),
                stages.stream().map(StageDto::from).toList()
        );
    }
}
