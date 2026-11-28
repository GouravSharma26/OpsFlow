package com.opsflow.identity.application;

import com.opsflow.audit.domain.AuditEvent;
import com.opsflow.audit.infrastructure.AuditEventRepository;
import com.opsflow.common.api.ApiException;
import com.opsflow.common.security.AuthProperties;
import com.opsflow.common.security.JwtService;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.identity.domain.RefreshToken;
import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.RefreshTokenRepository;
import com.opsflow.identity.infrastructure.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditEventRepository auditEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthProperties properties;
    private final LoginRateLimiter rateLimiter;
    private final Clock clock;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuditEventRepository auditEventRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthProperties properties,
            LoginRateLimiter rateLimiter,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditEventRepository = auditEventRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthSession login(String rawEmail, String rawPassword, String clientIp, String correlationId) {
        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);
        String rateKey = clientIp + ":" + normalizedEmail;
        rateLimiter.checkAndRecordAttempt(rateKey);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null || !user.isActive() || !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            auditEventRepository.save(new AuditEvent(
                    UUID.randomUUID(),
                    user != null ? user.getId() : null,
                    "AUTH_LOGIN_FAILED",
                    "USER",
                    user != null ? user.getId() : new UUID(0L, 0L),
                    "Failed login attempt",
                    Map.of("reason", user != null && !user.isActive() ? "ACCOUNT_INACTIVE" : "INVALID_CREDENTIALS"),
                    correlationId,
                    clock.instant()
            ));
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "Unauthorized",
                    "Invalid email or password.",
                    "INVALID_CREDENTIALS"
            );
        }

        rateLimiter.reset(rateKey);
        Instant now = clock.instant();
        String rawRefresh = generateOpaqueToken();
        RefreshToken refreshEntity = new RefreshToken(
                UUID.randomUUID(),
                user.getId(),
                sha256Hex(rawRefresh),
                now.plus(properties.refreshTokenTtl()),
                now
        );
        refreshTokenRepository.save(refreshEntity);

        auditEventRepository.save(new AuditEvent(
                UUID.randomUUID(),
                user.getId(),
                "AUTH_LOGIN_SUCCESS",
                "USER",
                user.getId(),
                "User authenticated",
                Map.of("role", user.getRole().name()),
                correlationId,
                now
        ));

        return toSession(user, rawRefresh);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthSession refresh(String rawRefreshToken, String correlationId) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw unauthorized("Refresh token is missing.", "REFRESH_TOKEN_MISSING");
        }

        Instant now = clock.instant();
        String tokenHash = sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> unauthorized("Refresh token is invalid.", "REFRESH_TOKEN_INVALID"));

        if (existing.isRevoked()) {
            refreshTokenRepository.revokeAllActiveForUser(existing.getUserId(), now);
            auditEventRepository.save(new AuditEvent(
                    UUID.randomUUID(),
                    existing.getUserId(),
                    "AUTH_REFRESH_REUSE_DETECTED",
                    "USER",
                    existing.getUserId(),
                    "Revoked refresh token reuse detected; all active sessions revoked",
                    null,
                    correlationId,
                    now
            ));
            throw unauthorized("Refresh token has been revoked.", "REFRESH_TOKEN_REVOKED");
        }

        if (existing.isExpired(now)) {
            throw unauthorized("Refresh token has expired.", "REFRESH_TOKEN_EXPIRED");
        }

        User user = userRepository.findById(existing.getUserId())
                .filter(User::isActive)
                .orElseThrow(() -> unauthorized("User account is inactive.", "ACCOUNT_INACTIVE"));

        String nextRawRefresh = generateOpaqueToken();
        RefreshToken replacement = new RefreshToken(
                UUID.randomUUID(),
                user.getId(),
                sha256Hex(nextRawRefresh),
                now.plus(properties.refreshTokenTtl()),
                now
        );
        refreshTokenRepository.save(replacement);
        existing.revoke(now, replacement.getId());
        refreshTokenRepository.save(existing);

        return toSession(user, nextRawRefresh);
    }

    @Transactional
    public void logout(String rawRefreshToken, String correlationId) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        Instant now = clock.instant();
        refreshTokenRepository.findByTokenHash(sha256Hex(rawRefreshToken)).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.revoke(now, null);
                refreshTokenRepository.save(token);
                auditEventRepository.save(new AuditEvent(
                        UUID.randomUUID(),
                        token.getUserId(),
                        "AUTH_LOGOUT",
                        "USER",
                        token.getUserId(),
                        "User logged out",
                        null,
                        correlationId,
                        now
                ));
            }
        });
    }

    public List<String> permissionsFor(UserRole role) {
        return switch (role) {
            case REQUESTER -> List.of("requests:create", "requests:read_own", "comments:write_public");
            case AGENT -> List.of("requests:read_queue", "requests:fulfil", "comments:write_internal");
            case MANAGER -> List.of("requests:read_department", "approvals:decide", "requests:assign", "reports:department");
            case ADMIN -> List.of("requests:read_all", "users:manage", "organisation:manage", "audit:read", "reports:org");
        };
    }

    private AuthSession toSession(User user, String rawRefreshToken) {
        String accessToken = jwtService.issueAccessToken(user);
        String csrfToken = generateOpaqueToken();
        UserPrincipal principal = new UserPrincipal(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole(),
                user.getDepartmentId()
        );
        return new AuthSession(
                accessToken,
                jwtService.accessTokenTtlSeconds(),
                rawRefreshToken,
                csrfToken,
                principal,
                permissionsFor(user.getRole())
        );
    }

    private ApiException unauthorized(String detail, String code) {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized", detail, code);
    }

    private static String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public record AuthSession(
            String accessToken,
            long expiresInSeconds,
            String refreshToken,
            String csrfToken,
            UserPrincipal user,
            List<String> permissions
    ) {
    }
}
