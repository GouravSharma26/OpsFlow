package com.opsflow.approvals.infrastructure;

import com.opsflow.approvals.domain.WorkflowStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WorkflowStageRepository extends JpaRepository<WorkflowStage, UUID> {

    List<WorkflowStage> findAllByWorkflowDefinitionIdOrderByStageOrderAsc(UUID workflowDefinitionId);
}
