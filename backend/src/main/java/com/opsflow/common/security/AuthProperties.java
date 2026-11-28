package com.opsflow.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
        String signingSecret,
        Duration accessTokenTtl,
        Duration refreshTokenTtl,
        boolean cookieSecure,
        String cookieSameSite,
        int loginMaxAttempts,
        Duration loginWindow
) {
    public AuthProperties {
        if (accessTokenTtl == null) {
            accessTokenTtl = Duration.ofMinutes(15);
        }
        if (refreshTokenTtl == null) {
            refreshTokenTtl = Duration.ofDays(7);
        }
        if (cookieSameSite == null || cookieSameSite.isBlank()) {
            cookieSameSite = "Lax";
        }
        if (loginMaxAttempts <= 0) {
            loginMaxAttempts = 10;
        }
        if (loginWindow == null) {
            loginWindow = Duration.ofMinutes(1);
        }
    }
}
