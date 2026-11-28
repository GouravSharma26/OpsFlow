package com.opsflow.common.security;

import com.opsflow.identity.domain.UserRole;

import java.util.UUID;

public record UserPrincipal(
        UUID id,
        String email,
        String displayName,
        UserRole role,
        UUID departmentId
) {
}
