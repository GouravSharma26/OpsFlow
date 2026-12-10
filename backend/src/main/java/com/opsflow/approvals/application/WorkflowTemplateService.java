package com.opsflow.approvals.application;

import com.opsflow.approvals.api.CreateWorkflowTemplatePayload;
import com.opsflow.approvals.api.WorkflowTemplateResponse;
import com.opsflow.approvals.domain.WorkflowDefinition;
import com.opsflow.approvals.domain.WorkflowStage;
import com.opsflow.approvals.infrastructure.WorkflowDefinitionRepository;
import com.opsflow.approvals.infrastructure.WorkflowStageRepository;
import com.opsflow.audit.domain.AuditEvent;
import com.opsflow.audit.infrastructure.AuditEventRepository;
import com.opsflow.common.api.ApiException;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.organisation.infrastructure.RequestCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class WorkflowTemplateService {

    private final WorkflowDefinitionRepository definitionRepository;
    private final WorkflowStageRepository stageRepository;
    private final RequestCategoryRepository categoryRepository;
    private final AuditEventRepository auditEventRepository;
    private final Clock clock;

    public WorkflowTemplateService(
            WorkflowDefinitionRepository definitionRepository,
            WorkflowStageRepository stageRepository,
            RequestCategoryRepository categoryRepository,
            AuditEventRepository auditEventRepository,
            Clock clock
    ) {
        this.definitionRepository = definitionRepository;
        this.stageRepository = stageRepository;
        this.categoryRepository = categoryRepository;
        this.auditEventRepository = auditEventRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<WorkflowTemplateResponse> listAll() {
        return definitionRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(def -> WorkflowTemplateResponse.from(
                        def,
                        stageRepository.findAllByWorkflowDefinitionIdOrderByStageOrderAsc(def.getId())
                ))
                .toList();
    }

    @Transactional
    public WorkflowTemplateResponse create(
            CreateWorkflowTemplatePayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        String name = payload.name().trim();
        if (payload.categoryId() != null && !categoryRepository.existsById(payload.categoryId())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Category",
                    "The specified category does not exist.", "INVALID_CATEGORY");
        }

        for (CreateWorkflowTemplatePayload.StagePayload stage : payload.stages()) {
            boolean hasRole = stage.approverRole() != null && !stage.approverRole().isBlank();
            boolean hasUser = stage.approverUserId() != null;
            if (!hasRole && !hasUser) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Stage",
                        "Each stage must specify an approverRole or approverUserId.", "INVALID_WORKFLOW_STAGE");
            }
            if (hasRole && !stage.approverRole().equals("MANAGER") && !stage.approverRole().equals("ADMIN")) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Stage Role",
                        "approverRole must be MANAGER or ADMIN.", "INVALID_WORKFLOW_STAGE");
            }
        }

        if (payload.active() && payload.categoryId() != null) {
            definitionRepository.findFirstByCategoryIdAndActiveTrueOrderByVersionDesc(payload.categoryId())
                    .ifPresent(existing -> {
                        existing.deactivate();
                        definitionRepository.saveAndFlush(existing);
                    });
        }

        int nextVersion = definitionRepository.findFirstByNameOrderByVersionDesc(name)
                .map(existing -> existing.getVersion() + 1)
                .orElse(1);

        Instant now = clock.instant();
        WorkflowDefinition def = definitionRepository.saveAndFlush(new WorkflowDefinition(
                UUID.randomUUID(),
                name,
                payload.categoryId(),
                nextVersion,
                payload.active(),
                actor.id(),
                now
        ));

        List<WorkflowStage> savedStages = new ArrayList<>();
        int order = 1;
        for (CreateWorkflowTemplatePayload.StagePayload stage : payload.stages()) {
            String role = stage.approverRole() != null && !stage.approverRole().isBlank()
                    ? stage.approverRole().trim()
                    : null;
            savedStages.add(stageRepository.saveAndFlush(new WorkflowStage(
                    UUID.randomUUID(),
                    def.getId(),
                    order++,
                    role,
                    stage.approverUserId(),
                    stage.required()
            )));
        }

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "WORKFLOW_CREATED",
                "WORKFLOW_DEFINITION",
                def.getId(),
                "Created workflow template " + def.getName() + " v" + def.getVersion(),
                Map.of("version", def.getVersion(), "active", def.isActive(), "stageCount", savedStages.size()),
                correlationId,
                now
        ));

        return WorkflowTemplateResponse.from(def, savedStages);
    }
}
