package com.opsflow.identity.api;

import com.opsflow.identity.domain.UserRole;

import java.util.List;
import java.util.UUID;

public record AuthUserResponse(
        UUID id,
        String email,
        String displayName,
        UserRole role,
        UUID departmentId,
        List<String> permissions
) {
}
