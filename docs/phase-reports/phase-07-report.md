# Phase 07 — Audit and Reporting

## Summary

Implemented Phase 07 append-only audit search/detail (`GET /api/v1/audit`, `GET /api/v1/audit/{id}`) for `ADMIN`, role-specific operational dashboard endpoints (`/api/v1/dashboard/{requester,agent,manager,admin}`) backed by PostgreSQL aggregate queries over persisted records, `405 Method Not Allowed` Problem Details handling in `GlobalExceptionHandler`, `AuditAndReportingIntegrationTest`, and frontend `DashboardPage` + `AuditLogPage`.

## Starting repository state

- Branch: `main` (Phase 06 pushed at commit `077965b`)
- Existing modules relevant to this phase: `audit`, `reporting` (planned), `requests`, `approvals`, `common/api`

## Scope completed

- [x] Added `AuditEventSpecifications`, `AuditEventSummaryResponse`, `AuditEventDetailResponse`, `AuditService`, and `AuditController` (`ADMIN`-only, paginated, append-only).
- [x] Added `ReportingRepository` (parameterised PostgreSQL aggregate queries), `ReportingService`, and `DashboardController` (`/api/v1/dashboard/requester`, `/agent`, `/manager`, `/admin`).
- [x] Added `HttpRequestMethodNotSupportedException` handler returning `405 METHOD_NOT_ALLOWED` Problem Details in `GlobalExceptionHandler`.
- [x] Added `AuditAndReportingIntegrationTest` verifying audit RBAC, non-deletable audit endpoint, and real persisted metrics across all 4 role dashboards.
- [x] Implemented frontend `DashboardPage` (Overview) and `AuditLogPage` (Admin Audit Log) and updated `AppShell.tsx` and `App.test.tsx`.

## Design decisions

- **Aggregate SQL in `ReportingRepository`:** Used parameterised `JdbcTemplate` aggregate queries (`COUNT`, `GROUP BY`, `FILTER`, `EXTRACT(EPOCH FROM ...)`) instead of loading entity graphs into memory.
- **Documented SLA compliance metric:** Calculated over a 30-day rolling window as `resolved_at <= sla_due_at` divided by total resolved requests in the window, returning `null` (`N/A` in UI) when the denominator is `0` and exposing both `slaComplianceDenominator` and `slaComplianceDefinition` in the API response.

## Files/modules changed

- `backend/src/main/java/com/opsflow/common/api/GlobalExceptionHandler.java`
- `backend/src/main/java/com/opsflow/audit/infrastructure/AuditEventRepository.java`, `AuditEventSpecifications.java`
- `backend/src/main/java/com/opsflow/audit/application/AuditService.java`
- `backend/src/main/java/com/opsflow/audit/api/AuditEventSummaryResponse.java`, `AuditEventDetailResponse.java`, `AuditController.java`
- `backend/src/main/java/com/opsflow/reporting/infrastructure/ReportingRepository.java`
- `backend/src/main/java/com/opsflow/reporting/application/ReportingService.java`
- `backend/src/main/java/com/opsflow/reporting/api/...` (`RequesterDashboardResponse`, `AgentDashboardResponse`, `ManagerDashboardResponse`, `AdminDashboardResponse`, `DashboardController`)
- `backend/src/test/java/com/opsflow/reporting/AuditAndReportingIntegrationTest.java`
- `frontend/src/features/audit/api.ts`, `AuditLogPage.tsx`
- `frontend/src/features/dashboard/api.ts`, `DashboardPage.tsx`
- `frontend/src/app/AppShell.tsx`, `frontend/src/App.test.tsx`
- `docs/phase-reports/phase-07-plan.md`, `docs/phase-reports/phase-07-report.md`

## Database migrations

None in Phase 07 (uses `V1`–`V4` schema).

## API/UI changes

- Added `GET /api/v1/audit` and `GET /api/v1/audit/{id}`.
- Added `GET /api/v1/dashboard/requester`, `/agent`, `/manager`, `/admin`.
- Wired `DashboardPage` (`Overview`) and `AuditLogPage` (`Audit Log`) in `AppShell`.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'; Set-Location backend; .\mvnw.cmd -B test` | Passed (exit 0) | 25 tests run, 0 failures, 0 errors, 0 skipped (includes `AuditAndReportingIntegrationTest`). |
| `Set-Location frontend; npm run typecheck` | Passed (exit 0) | `tsc -b --noEmit` with `strict: true`. |
| `Set-Location frontend; npm run lint` | Passed (exit 0) | `eslint .` (0 errors, 1 pre-existing warning in `AuthContext.tsx`). |
| `Set-Location frontend; npm run test` | Passed (exit 0) | Vitest: 1 file, 2 tests passed. |
| `Set-Location frontend; npm run build` | Passed (exit 0) | `tsc -b && vite build` succeeded. |

## Manual verification

- Verified `AuditAndReportingIntegrationTest` confirms `DELETE /api/v1/audit/{id}` returns 405, non-admins receive 403, and manager dashboard enforces department scoping.

## Security and data-integrity considerations

- Audit endpoints are read-only and restricted to `ADMIN`.
- Manager dashboard enforces `AccessPolicy.canManageDepartment` on optional `departmentId` parameter.

## Known limitations / deferred work

- Administration CRUD pages (users, departments, categories, workflow templates, SLA policies) are scheduled for Phase 08.

## Documentation updated

- Added `docs/phase-reports/phase-07-plan.md` and `docs/phase-reports/phase-07-report.md`.

## Git status

Committed and pushed Phase 07 to `origin/main`.

## Next phase recommendation

Proceed to **Phase 08 — Administration and UX completion** (admin CRUD APIs and UI for users, departments, categories, workflow templates, and SLA policies).
