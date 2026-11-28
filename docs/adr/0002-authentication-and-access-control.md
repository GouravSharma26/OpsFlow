# ADR 0002 — Authentication and Access Control

## Status

Accepted (Phase 03)

## Context

OpsFlow requires secure authentication for an internal enterprise React SPA talking to a Spring Boot 3.x REST API (`/api/v1`), with:

- Zero token storage in browser `localStorage` or `sessionStorage`.
- Backend-enforced RBAC (`REQUESTER`, `AGENT`, `MANAGER`, `ADMIN`) and object-level resource checks.
- Immediate enforcement when an account is deactivated (`active = false`).
- CSRF protection for cookie-backed endpoints.

## Decision

1. **Short-lived JWT access token in frontend memory:**
   - Issued on `/api/v1/auth/login` and `/api/v1/auth/refresh` with a 15-minute TTL, signed with HMAC-SHA256 (`AUTH_SIGNING_SECRET`).
   - Sent by the React client in the `Authorization: Bearer <token>` header.
   - Stored only in React application memory (never `localStorage` or `sessionStorage`).
2. **Opaque rotating refresh token in `HttpOnly` cookie:**
   - Stored in `opsflow_refresh` cookie (`HttpOnly`, `SameSite=Lax`, `Path=/api/v1/auth`, `Secure=true` in production).
   - Only the SHA-256 hash of the refresh token is persisted in PostgreSQL (`refresh_tokens` table).
   - Every `/api/v1/auth/refresh` call rotates the token (revokes the old row, issues a new row) and checks `user.isActive()`.
   - Reuse of an already-revoked refresh token revokes all active refresh tokens for that user.
3. **CSRF protection on cookie-authenticated auth endpoints:**
   - Login and refresh set a readable `opsflow_csrf` cookie (`HttpOnly=false`, `SameSite=Lax`).
   - `/api/v1/auth/refresh` and `/api/v1/auth/logout` require the `X-CSRF-Token` header to match the `opsflow_csrf` cookie.
4. **Password hashing and login throttling:**
   - Passwords are hashed with `BCryptPasswordEncoder`.
   - `/api/v1/auth/login` enforces per-key rate limiting (HTTP `429` Problem Details on excess attempts).
5. **Stateless Spring Security + object-level `AccessPolicy`:**
   - `SessionCreationPolicy.STATELESS` with custom `AuthenticationEntryPoint` (401 Problem Details) and `AccessDeniedHandler` (403 Problem Details).
   - Role checks via `@PreAuthorize` and object-level resource checks via `AccessPolicy`.

## Consequences

- Refreshing the browser tab silently restores the session via `/api/v1/auth/refresh` using the `HttpOnly` cookie without exposing long-lived credentials to JavaScript.
- Deactivating a user blocks both new logins and refresh attempts immediately, and the JWT filter verifies `user.isActive()` on each request.
- Production deployments must set a strong `AUTH_SIGNING_SECRET` (at least 32 bytes) and `APP_AUTH_COOKIE_SECURE=true` over TLS.
