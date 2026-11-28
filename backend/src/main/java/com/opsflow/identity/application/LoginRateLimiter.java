package com.opsflow.identity.application;

import com.opsflow.common.api.ApiException;
import com.opsflow.common.security.AuthProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginRateLimiter {

    private final AuthProperties properties;
    private final Clock clock;
    private final Map<String, AttemptWindow> attempts = new ConcurrentHashMap<>();

    public LoginRateLimiter(AuthProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void checkAndRecordAttempt(String key) {
        Instant now = clock.instant();
        AttemptWindow updated = attempts.compute(key, (k, existing) -> {
            if (existing == null || !now.isBefore(existing.windowStart().plus(properties.loginWindow()))) {
                return new AttemptWindow(now, 1);
            }
            return new AttemptWindow(existing.windowStart(), existing.count() + 1);
        });

        if (updated.count() > properties.loginMaxAttempts()) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too Many Requests",
                    "Too many login attempts. Please wait and try again.",
                    "LOGIN_RATE_LIMITED"
            );
        }
    }

    public void reset(String key) {
        attempts.remove(key);
    }

    private record AttemptWindow(Instant windowStart, int count) {
    }
}
