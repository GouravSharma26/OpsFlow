package com.opsflow.identity.api;

import com.opsflow.common.api.ApiException;
import com.opsflow.common.api.CorrelationIdFilter;
import com.opsflow.common.security.AuthProperties;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.identity.application.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public static final String REFRESH_COOKIE_NAME = "opsflow_refresh";
    public static final String CSRF_COOKIE_NAME = "opsflow_csrf";
    public static final String CSRF_HEADER_NAME = "X-CSRF-Token";

    private final AuthService authService;
    private final AuthProperties properties;

    public AuthController(AuthService authService, AuthProperties properties) {
        this.authService = authService;
        this.properties = properties;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthTokenResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        AuthService.AuthSession session = authService.login(
                request.email(),
                request.password(),
                httpRequest.getRemoteAddr(),
                correlationId(httpRequest)
        );
        writeAuthCookies(httpResponse, session.refreshToken(), session.csrfToken());
        return ResponseEntity.ok(toTokenResponse(session));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthTokenResponse> refresh(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        verifyCsrf(httpRequest);
        String refreshCookie = readCookie(httpRequest, REFRESH_COOKIE_NAME);
        AuthService.AuthSession session = authService.refresh(refreshCookie, correlationId(httpRequest));
        writeAuthCookies(httpResponse, session.refreshToken(), session.csrfToken());
        return ResponseEntity.ok(toTokenResponse(session));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        String refreshCookie = readCookie(httpRequest, REFRESH_COOKIE_NAME);
        if (refreshCookie != null && !refreshCookie.isBlank()) {
            verifyCsrf(httpRequest);
            authService.logout(refreshCookie, correlationId(httpRequest));
        }
        clearAuthCookies(httpResponse);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public AuthUserResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return new AuthUserResponse(
                principal.id(),
                principal.email(),
                principal.displayName(),
                principal.role(),
                principal.departmentId(),
                authService.permissionsFor(principal.role())
        );
    }

    private AuthTokenResponse toTokenResponse(AuthService.AuthSession session) {
        UserPrincipal u = session.user();
        return new AuthTokenResponse(
                session.accessToken(),
                session.expiresInSeconds(),
                new AuthUserResponse(u.id(), u.email(), u.displayName(), u.role(), u.departmentId(), session.permissions())
        );
    }

    private void verifyCsrf(HttpServletRequest request) {
        String cookieToken = readCookie(request, CSRF_COOKIE_NAME);
        String headerToken = request.getHeader(CSRF_HEADER_NAME);
        if (cookieToken == null || cookieToken.isBlank() || !cookieToken.equals(headerToken)) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Forbidden",
                    "Missing or invalid CSRF token.",
                    "CSRF_INVALID"
            );
        }
    }

    private void writeAuthCookies(HttpServletResponse response, String refreshToken, String csrfToken) {
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite(properties.cookieSameSite())
                .path("/api/v1/auth")
                .maxAge(properties.refreshTokenTtl())
                .build();

        ResponseCookie csrfCookie = ResponseCookie.from(CSRF_COOKIE_NAME, csrfToken)
                .httpOnly(false)
                .secure(properties.cookieSecure())
                .sameSite(properties.cookieSameSite())
                .path("/")
                .maxAge(properties.refreshTokenTtl())
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
    }

    private void clearAuthCookies(HttpServletResponse response) {
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite(properties.cookieSameSite())
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build();

        ResponseCookie csrfCookie = ResponseCookie.from(CSRF_COOKIE_NAME, "")
                .httpOnly(false)
                .secure(properties.cookieSecure())
                .sameSite(properties.cookieSameSite())
                .path("/")
                .maxAge(Duration.ZERO)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
    }

    private static String readCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private static String correlationId(HttpServletRequest request) {
        Object attr = request.getAttribute(CorrelationIdFilter.REQUEST_ATTRIBUTE);
        return attr instanceof String s ? s : null;
    }
}
