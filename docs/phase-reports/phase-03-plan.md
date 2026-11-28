# Phase 03 Plan — Authentication and Access Control

## Current state

- Phase 02 is complete: PostgreSQL 16 + Flyway (`V1__init_core_schema.sql`), core JPA entities (`User`, `Department`, `RequestCategory`, `ServiceRequest`, `RequestComment`, `AuditEvent`, `OutboxEvent`), `GlobalExceptionHandler`, `Clock`, and `PostgresRequestKeyGenerator` are implemented and verified.
- Spring Security is not yet configured; `/api/v1/auth/*` endpoints and frontend authentication do not exist yet.

## Objective

Implement secure authentication, password hashing, rotating refresh tokens, CSRF protection on cookie endpoints, login rate limiting, backend role + object-level access enforcement, and frontend in-memory auth bootstrap with role-aware navigation.

## Scope

### In scope

- Document authentication architecture in `docs/adr/0002-authentication-and-access-control.md`.
- Add `spring-boot-starter-security`, `spring-security-test`, and `jjwt` (`0.12.6`) to `backend/pom.xml`.
- Flyway `V2__auth_refresh_tokens.sql` (`refresh_tokens` table) and update `R__seed_local_data.sql` with a valid BCrypt hash for the local synthetic demo accounts.
- `JwtService`, `AuthProperties`, `JwtAuthenticationFilter`, `SecurityConfig` (stateless, 401/403 Problem Details, CORS).
- `LoginRateLimiter`, `AuthService`, `AuthController` (`/api/v1/auth/login`, `/refresh`, `/logout`, `/me`) with audit logging (`AUTH_LOGIN_SUCCESS`, `AUTH_LOGIN_FAILED`, `AUTH_LOGOUT`).
- `AccessPolicy` component for object-level access checks (request ownership, department scope, active approver, admin).
- Frontend `AuthProvider` (in-memory token only), `SignInPage`, and role-aware `AppShell` navigation.
- Security integration tests (unauthenticated 401, wrong-role 403, cross-user/cross-department access denied, deactivated user rejected, refresh rotation & reuse revocation, CSRF check, login rate limit) and frontend auth/nav tests.

### Out of scope

- Service request CRUD/transition endpoints (Phase 04).
- User/department/category admin CRUD endpoints (Phase 08).

## Modules / files expected to change

- `docs/adr/0002-authentication-and-access-control.md`
- `backend/pom.xml`
- `backend/src/main/resources/application.yml`, `application-local.yml`
- `backend/src/main/resources/db/migration/V2__auth_refresh_tokens.sql`
- `backend/src/main/resources/db/seed/local/R__seed_local_data.sql`
- `backend/src/main/java/com/opsflow/identity/...` (domain, infrastructure, application, api)
- `backend/src/main/java/com/opsflow/common/security/...` (SecurityConfig, JwtService, JwtAuthenticationFilter, AccessPolicy, AuthProperties)
- `backend/src/test/java/com/opsflow/...` (AuthIntegrationTest, AccessPolicyTest, PostgresIntegrationTestBase)
- `frontend/src/...` (auth context, API client, SignInPage, role-aware AppShell, tests)
- `docs/phase-reports/phase-03-report.md`

## Acceptance criteria

- [ ] Passwords hashed with BCrypt; deactivated users cannot authenticate or use tokens.
- [ ] Access tokens are held only in frontend memory (never `localStorage`/`sessionStorage`).
- [ ] Refresh tokens are rotated server-side with SHA-256 hashes in DB and `HttpOnly` cookie + CSRF header check.
- [ ] Protected endpoints enforce role and object-level permissions server-side (401/403 Problem Details).
- [ ] All backend and frontend tests pass.
