package com.opsflow.identity.api;

public record AuthTokenResponse(
        String accessToken,
        long expiresInSeconds,
        AuthUserResponse user
) {
}
