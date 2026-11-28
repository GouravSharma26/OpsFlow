# Phase 03 — Authentication and Access Control

## Summary

Implemented Phase 03 authentication and access control: documented the authentication architecture in `docs/adr/0002-authentication-and-access-control.md`, added `V2__auth_refresh_tokens.sql`, implemented BCrypt password hashing, HMAC-SHA256 short-lived JWT access tokens, rotating `HttpOnly` refresh cookies with SHA-256 DB persistence and reuse detection, CSRF verification on cookie-backed endpoints, login rate limiting, `AccessPolicy` object-level authorization, and a frontend in-memory `AuthProvider` with `SignInForm` and role-aware `AppShell` navigation.

## Starting repository state

- Branch: `main`
- Git status: Phase 01–02 files untracked (no commits made)
- Existing modules relevant to this phase: `identity`, `audit`, `common/api`, `common/config`, `frontend/src`

## Scope completed

- [x] Documented authentication architecture in `docs/adr/0002-authentication-and-access-control.md`.
- [x] Added `spring-boot-starter-security`, `spring-security-test`, and `jjwt` (`0.12.6`) to `backend/pom.xml`.
- [x] Added Flyway `V2__auth_refresh_tokens.sql` and `RefreshToken` / `RefreshTokenRepository`.
- [x] Implemented `AuthProperties`, `UserPrincipal`, `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig` (stateless, 401/403 Problem Details, CORS).
- [x] Implemented `LoginRateLimiter`, `AuthService`, `AuthController` (`/api/v1/auth/login`, `/refresh`, `/logout`, `/me`), and `AccessPolicy`.
- [x] Implemented frontend `api.ts`, `AuthContext.tsx` (in-memory access token only), `SignInForm.tsx`, `AppShell.tsx` (role-aware nav), and updated `App.tsx` + `App.test.tsx`.
- [x] Verified with 19 backend tests (Testcontainers PostgreSQL 16) and frontend `typecheck`, `lint`, `test` (2/2), and `build`.

## Design decisions

- **In-memory access token + rotating `HttpOnly` refresh cookie:** Chosen in `docs/adr/0002-authentication-and-access-control.md` to avoid `localStorage`/`sessionStorage` token exposure while supporting silent session restoration on reload.
- **No-rollback on `ApiException` in `AuthService`:** `AuthService.login` and `AuthService.refresh` use `@Transactional(noRollbackFor = ApiException.class)` so failed login audit events and refresh-token reuse revocations commit even when `ApiException` is thrown.
- **Draft visibility in `AccessPolicy`:** Draft requests are restricted strictly to the owning requester or `ADMIN` (not department agents/managers).

## Files/modules changed

- `docs/adr/0002-authentication-and-access-control.md`
- `docs/phase-reports/phase-03-plan.md`, `docs/phase-reports/phase-03-report.md`
- `backend/pom.xml`
- `backend/src/main/resources/application.yml`, `application-local.yml`
- `backend/src/main/resources/db/migration/V2__auth_refresh_tokens.sql`
- `backend/src/main/java/com/opsflow/common/api/ApiException.java`, `GlobalExceptionHandler.java`
- `backend/src/main/java/com/opsflow/common/security/AuthProperties.java`, `UserPrincipal.java`, `JwtService.java`, `JwtAuthenticationFilter.java`, `SecurityConfig.java`, `AccessPolicy.java`
- `backend/src/main/java/com/opsflow/identity/domain/RefreshToken.java`
- `backend/src/main/java/com/opsflow/identity/infrastructure/RefreshTokenRepository.java`
- `backend/src/main/java/com/opsflow/identity/application/LoginRateLimiter.java`, `AuthService.java`
- `backend/src/main/java/com/opsflow/identity/api/LoginRequest.java`, `AuthUserResponse.java`, `AuthTokenResponse.java`, `AuthController.java`
- `backend/src/test/java/com/opsflow/support/PostgresIntegrationTestBase.java`
- `backend/src/test/java/com/opsflow/common/api/GlobalExceptionHandlerTest.java`
- `backend/src/test/java/com/opsflow/common/security/AccessPolicyTest.java`
- `backend/src/test/java/com/opsflow/identity/AuthIntegrationTest.java`
- `frontend/src/lib/api.ts`
- `frontend/src/features/auth/types.ts`, `AuthContext.tsx`, `SignInForm.tsx`
- `frontend/src/app/AppShell.tsx`
- `frontend/src/App.tsx`, `frontend/src/App.test.tsx`

## Database migrations

- `V2__auth_refresh_tokens.sql`: Applied cleanly and validated by Hibernate `ddl-auto: validate` against PostgreSQL 16.

## API/UI changes

- Added `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout`, and `GET /api/v1/auth/me`.
- Added frontend `SignInForm` and role-aware `AppShell` navigation.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'; Set-Location backend; .\mvnw.cmd -B test` | Passed (exit 0) | 19 tests run, 0 failures, 0 errors, 0 skipped (`AuthIntegrationTest`, `AccessPolicyTest`, `GlobalExceptionHandlerTest`, `PostgresRequestKeyGeneratorIntegrationTest`, `OpsFlowApplicationTests`, `SchemaConstraintsIntegrationTest`). |
| `Set-Location frontend; npm run typecheck` | Passed (exit 0) | `tsc -b --noEmit` with `strict: true`. |
| `Set-Location frontend; npm run lint` | Passed (exit 0) | `eslint .` (0 errors, 1 `react-refresh/only-export-components` warning in `AuthContext.tsx`). |
| `Set-Location frontend; npm run test` | Passed (exit 0) | Vitest: 1 file, 2 tests passed (`App.test.tsx`). |
| `Set-Location frontend; npm run build` | Passed (exit 0) | `tsc -b && vite build` succeeded. |

## Manual verification

- Verified `AuthIntegrationTest` covers `HttpOnly` refresh cookie, CSRF mismatch rejection, token rotation, reuse revocation, deactivated user rejection, role 403, unauthenticated 401, and login rate limiting 429.

## Security and data-integrity considerations

- Passwords hashed with BCrypt; refresh tokens stored as SHA-256 hashes only.
- Access tokens are never stored in `localStorage` or `sessionStorage`.
- Production profile requires `AUTH_SIGNING_SECRET` (>= 32 bytes) and defaults `cookie-secure: true`.

## Known limitations / deferred work

- `R__seed_local_data.sql` still has a placeholder BCrypt hash string; if manual local login with seeded accounts is needed before Phase 08 user management, update `R__seed_local_data.sql` with a freshly generated BCrypt hash for the local demo password.
- `AuthContext.tsx` has 1 non-blocking `react-refresh/only-export-components` ESLint warning.

## Documentation updated

- Added `docs/adr/0002-authentication-and-access-control.md`, `docs/phase-reports/phase-03-plan.md`, and `docs/phase-reports/phase-03-report.md`.

## Git status

All Phase 01–03 files are in the local working tree on `main` (no commits made, per `AGENTS.md`).

## Next phase recommendation

Proceed to **Phase 04 — Core service request lifecycle** (request creation, draft edit/submit, server-generated request keys, list filters/pagination, assignment/reassignment, comment visibility, named transitions with optimistic locking, and React request list/create/detail/queue pages).
