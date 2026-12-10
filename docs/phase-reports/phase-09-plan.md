# Phase 09 Plan — End-to-End Reliability and Security Hardening

## Current state

- Phases 00–08 are complete (`Phase 08` awaiting full Docker-backed backend verification alongside Phase 09).
- Backend has 116 main classes and 12 test classes; frontend has Vitest component tests.
- Security response headers, correlation ID log pattern, outbox retry failure tests, systematic role-access matrix tests, and Playwright E2E tests are not yet added.

## Objective

Harden security headers and structured logging, expand domain unit tests, outbox retry/failure tests, and cross-role access matrix tests, eliminate frontend lint warnings, expand frontend interaction tests, and add a Playwright E2E suite covering the core requester-to-resolution journey.

## Scope

### In scope

- `SecurityConfig`: add `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`.
- `application.yml`: include `%X{correlationId}` in console log pattern.
- `ServiceRequestDomainTest` (pure JUnit 5 state machine unit tests).
- `OutboxRetryTest` (verifying retry backoff, `FAILED` after max attempts, and sanitized `lastErrorCode`).
- `RoleAccessMatrixIntegrationTest` (allowed/denied matrix across all 4 roles and key endpoints).
- Frontend: resolve `react-refresh/only-export-components` lint warning, expand Vitest interaction tests, and add Playwright E2E configuration and spec (`frontend/e2e/opsflow.spec.ts`).
- Run full backend PostgreSQL Testcontainers suite (covering Phases 08 & 09) and frontend checks.

### Out of scope

- Production Dockerfiles and deployment runbooks (Phase 10).

## Acceptance criteria

- [ ] All backend unit and PostgreSQL integration tests (including Phases 08 & 09) pass.
- [ ] Frontend `typecheck`, `lint` (0 errors, 0 warnings), `test`, and `build` pass.
- [ ] Playwright E2E spec is in place and verified.
