package com.opsflow.organisation.application;

import com.opsflow.audit.domain.AuditEvent;
import com.opsflow.audit.infrastructure.AuditEventRepository;
import com.opsflow.common.api.ApiException;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
import com.opsflow.organisation.api.CategoryResponse;
import com.opsflow.organisation.api.CreateCategoryPayload;
import com.opsflow.organisation.api.CreateDepartmentPayload;
import com.opsflow.organisation.api.DepartmentResponse;
import com.opsflow.organisation.api.UpdateCategoryPayload;
import com.opsflow.organisation.api.UpdateDepartmentPayload;
import com.opsflow.organisation.domain.Department;
import com.opsflow.organisation.domain.RequestCategory;
import com.opsflow.organisation.infrastructure.DepartmentRepository;
import com.opsflow.organisation.infrastructure.RequestCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class OrganisationAdminService {

    private final DepartmentRepository departmentRepository;
    private final RequestCategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final AuditEventRepository auditEventRepository;
    private final Clock clock;

    public OrganisationAdminService(
            DepartmentRepository departmentRepository,
            RequestCategoryRepository categoryRepository,
            UserRepository userRepository,
            AuditEventRepository auditEventRepository,
            Clock clock
    ) {
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.auditEventRepository = auditEventRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listDepartments(UserPrincipal actor) {
        return departmentRepository.findAllByOrderByNameAsc().stream()
                .filter(d -> actor.role() == UserRole.ADMIN || d.isActive())
                .map(DepartmentResponse::from)
                .toList();
    }

    @Transactional
    public DepartmentResponse createDepartment(
            CreateDepartmentPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        String code = payload.code().trim().toUpperCase(Locale.ROOT);
        if (departmentRepository.findByCode(code).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Conflict",
                    "A department with this code already exists.", "DEPARTMENT_CODE_CONFLICT");
        }
        if (payload.managerUserId() != null && !userRepository.existsById(payload.managerUserId())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Manager",
                    "The specified manager user does not exist.", "INVALID_MANAGER");
        }

        Instant now = clock.instant();
        Department saved = departmentRepository.saveAndFlush(new Department(
                UUID.randomUUID(),
                code,
                payload.name().trim(),
                payload.managerUserId(),
                payload.active(),
                now
        ));

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "DEPARTMENT_CREATED",
                "DEPARTMENT",
                saved.getId(),
                "Created department " + saved.getCode(),
                Map.of("name", saved.getName(), "active", saved.isActive()),
                correlationId,
                now
        ));
        return DepartmentResponse.from(saved);
    }

    @Transactional
    public DepartmentResponse updateDepartment(
            UUID id,
            UpdateDepartmentPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "Department not found.", "DEPARTMENT_NOT_FOUND"));
        if (payload.managerUserId() != null && !userRepository.existsById(payload.managerUserId())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Manager",
                    "The specified manager user does not exist.", "INVALID_MANAGER");
        }

        Instant now = clock.instant();
        dept.updateDetails(payload.name().trim(), payload.managerUserId(), payload.active(), now);
        Department saved = departmentRepository.saveAndFlush(dept);

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "DEPARTMENT_UPDATED",
                "DEPARTMENT",
                saved.getId(),
                "Updated department " + saved.getCode(),
                Map.of("name", saved.getName(), "active", saved.isActive()),
                correlationId,
                now
        ));
        return DepartmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories(boolean includeInactive, UserPrincipal actor) {
        boolean showAll = includeInactive && actor.role() == UserRole.ADMIN;
        List<RequestCategory> items = showAll
                ? categoryRepository.findAllByOrderByNameAsc()
                : categoryRepository.findAllByActiveTrueOrderByNameAsc();
        return items.stream().map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse createCategory(
            CreateCategoryPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        String code = payload.code().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.findByCode(code).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Conflict",
                    "A category with this code already exists.", "CATEGORY_CODE_CONFLICT");
        }

        Instant now = clock.instant();
        RequestCategory saved = categoryRepository.saveAndFlush(new RequestCategory(
                UUID.randomUUID(),
                code,
                payload.name().trim(),
                payload.description() != null ? payload.description().trim() : null,
                payload.active(),
                payload.requiresApproval(),
                now
        ));

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "CATEGORY_CREATED",
                "CATEGORY",
                saved.getId(),
                "Created category " + saved.getCode(),
                Map.of("requiresApproval", saved.isRequiresApproval(), "active", saved.isActive()),
                correlationId,
                now
        ));
        return CategoryResponse.from(saved);
    }

    @Transactional
    public CategoryResponse updateCategory(
            UUID id,
            UpdateCategoryPayload payload,
            UserPrincipal actor,
            String correlationId
    ) {
        RequestCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "Category not found.", "CATEGORY_NOT_FOUND"));

        Instant now = clock.instant();
        category.update(
                payload.name().trim(),
                payload.description() != null ? payload.description().trim() : null,
                payload.active(),
                payload.requiresApproval(),
                now
        );
        RequestCategory saved = categoryRepository.saveAndFlush(category);

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                actor.id(),
                "CATEGORY_UPDATED",
                "CATEGORY",
                saved.getId(),
                "Updated category " + saved.getCode(),
                Map.of("requiresApproval", saved.isRequiresApproval(), "active", saved.isActive()),
                correlationId,
                now
        ));
        return CategoryResponse.from(saved);
    }
}
