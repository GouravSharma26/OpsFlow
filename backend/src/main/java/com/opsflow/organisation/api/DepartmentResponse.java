package com.opsflow.organisation.api;

import com.opsflow.organisation.domain.Department;

import java.time.Instant;
import java.util.UUID;

public record DepartmentResponse(
        UUID id,
        String code,
        String name,
        UUID managerUserId,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static DepartmentResponse from(Department dept) {
        return new DepartmentResponse(
                dept.getId(),
                dept.getCode(),
                dept.getName(),
                dept.getManagerUserId(),
                dept.isActive(),
                dept.getCreatedAt(),
                dept.getUpdatedAt()
        );
    }
}
