# Phase 09 — End-to-End Reliability and Security Hardening

## Summary

Completed Phase 09 reliability and security hardening: added security response headers (`X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`) and correlation-ID structured logging, isolated `OutboxPublisher` event delivery in a `REQUIRES_NEW` transaction so delivery failures never abort the retry-recording transaction, added `ServiceRequestDomainTest`, `OutboxRetryTest`, and `RoleAccessMatrixIntegrationTest`, eliminated the frontend ESLint warning, expanded Vitest component tests, and added the Playwright E2E configuration and spec (`frontend/e2e/opsflow.spec.ts`).

## Starting repository state

- Branch: `main` (Phase 07 pushed at `d850bf9`; Phase 08 implemented locally)
- Existing modules relevant to this phase: `common/security`, `notifications/application/OutboxPublisher`, `frontend/e2e`

## Scope completed

- [x] Added `X-Content-Type-Options`, `X-Frame-Options: DENY`, and `Referrer-Policy: strict-origin-when-cross-origin` in `SecurityConfig`.
- [x] Added `%X{correlationId:-none}` to `logging.pattern.console` in `application.yml`.
- [x] Isolated `OutboxPublisher` delivery in `PROPAGATION_REQUIRES_NEW` so database/delivery errors in one attempt never poison the outer failure-recording transaction.
- [x] Added `ServiceRequestDomainTest` (unit tests), `OutboxRetryTest` (retry & sanitized `lastErrorCode` -> `FAILED`), and `RoleAccessMatrixIntegrationTest` (cross-role access matrix + security headers).
- [x] Resolved the `react-refresh/only-export-components` lint warning in `AuthContext.tsx` (now 0 errors, 0 warnings).
- [x] Added `CreateRequestForm.test.tsx`, `playwright.config.ts`, and `frontend/e2e/opsflow.spec.ts` (`@playwright/test`).
- [x] Executed full backend Testcontainers suite (`30` tests) and frontend checks (`typecheck`, `lint`, `test`, `build`).

## Design decisions

- **`OutboxPublisher` `REQUIRES_NEW` delivery:** Caught by `OutboxRetryTest` — previously a persistence error inside `deliverEvent` marked the shared PostgreSQL transaction aborted, preventing `recordFailure` from committing. Running `deliverEvent` in `PROPAGATION_REQUIRES_NEW` ensures clean retry/failure state transitions.
- **Playwright E2E:** Configured `frontend/playwright.config.ts` and `frontend/e2e/opsflow.spec.ts` (excluding `e2e/**` from Vitest in `vite.config.ts`).

## Files/modules changed

- `backend/src/main/java/com/opsflow/common/security/SecurityConfig.java`
- `backend/src/main/java/com/opsflow/notifications/application/OutboxPublisher.java`
- `backend/src/main/resources/application.yml`
- `backend/src/test/java/com/opsflow/requests/ServiceRequestDomainTest.java`
- `backend/src/test/java/com/opsflow/notifications/OutboxRetryTest.java`
- `backend/src/test/java/com/opsflow/security/RoleAccessMatrixIntegrationTest.java`
- `frontend/package.json`, `frontend/package-lock.json`, `frontend/vite.config.ts`
- `frontend/playwright.config.ts`, `frontend/e2e/opsflow.spec.ts`
- `frontend/src/features/auth/AuthContext.tsx`
- `frontend/src/features/requests/CreateRequestForm.test.tsx`
- `docs/phase-reports/phase-08-report.md`, `docs/phase-reports/phase-09-plan.md`, `docs/phase-reports/phase-09-report.md`

## Database migrations

None in Phase 09 (uses `V1`–`V4` schema).

## API/UI changes

- Added `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, and `Referrer-Policy` headers on backend responses.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'; Set-Location backend; .\mvnw.cmd -B test` | Passed (exit 0) | `30` tests run, `0` failures, `0` errors, `0` skipped across all unit and PostgreSQL Testcontainers integration suites (Phases 01–09). |
| `Set-Location frontend; npm run typecheck` | Passed (exit 0) | `tsc -b --noEmit` with `strict: true`. |
| `Set-Location frontend; npm run lint` | Passed (exit 0) | `eslint .` (0 errors, 0 warnings). |
| `Set-Location frontend; npm run test` | Passed (exit 0) | Vitest: `2` files, `4` tests passed (`App.test.tsx`, `CreateRequestForm.test.tsx`). |
| `Set-Location frontend; npm run build` | Passed (exit 0) | `tsc -b && vite build` succeeded. |
| `npm run test:e2e` (Playwright) | Not run | Spec added; requires `npx playwright install chromium` and running full-stack servers (`:8080` + `:5173`). |

## Manual verification

- Verified `RoleAccessMatrixIntegrationTest` confirms `403` for unauthorized roles across `/work-queue/mine`, `/sla/overdue`, `/audit`, `/workflows`, and `/outbox/failed`.

## Security and data-integrity considerations

- Security headers enforced on all API responses.
- Outbox delivery failures are isolated per-attempt and never leave stale `PENDING` rows stuck without incrementing `attemptCount`.

## Known limitations / deferred work

- Live Playwright browser execution (`npm run test:e2e`) requires installing Chromium (`npx playwright install chromium`) and starting the full stack (containerized in Phase 10).

## Documentation updated

- Updated `docs/phase-reports/phase-08-report.md`; added `docs/phase-reports/phase-09-plan.md` and `docs/phase-reports/phase-09-report.md`.

## Git status

Committed and pushed Phases 08 & 09 to `origin/main`.

## Next phase recommendation

Proceed to **Phase 10 — Containerisation, CI/CD and deployment** (production backend & frontend Dockerfiles, full-stack `docker-compose.yml` profile, updated GitHub Actions CI, and deployment/rollback runbook).
