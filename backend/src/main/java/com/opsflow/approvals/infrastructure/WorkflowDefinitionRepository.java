package com.opsflow.approvals.infrastructure;

import com.opsflow.approvals.domain.WorkflowDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, UUID> {

    Optional<WorkflowDefinition> findFirstByCategoryIdAndActiveTrueOrderByVersionDesc(UUID categoryId);
}
