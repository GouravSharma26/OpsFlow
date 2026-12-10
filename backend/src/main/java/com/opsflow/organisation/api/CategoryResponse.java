package com.opsflow.organisation.api;

import com.opsflow.organisation.domain.RequestCategory;

import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String code,
        String name,
        String description,
        boolean active,
        boolean requiresApproval
) {
    public static CategoryResponse from(RequestCategory category) {
        return new CategoryResponse(
                category.getId(),
                category.getCode(),
                category.getName(),
                category.getDescription(),
                category.isActive(),
                category.isRequiresApproval()
        );
    }
}
