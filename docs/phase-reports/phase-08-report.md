# Phase 08 — Administration and UX Completion

## Summary

Implemented Phase 08 platform administration APIs and UI: user management (`/api/v1/users`), department and category management (`/api/v1/departments`, `/api/v1/categories`), versioned approval workflow template management (`/api/v1/workflows`), `AdminIntegrationTest`, frontend `AdminPage` (Users, Departments, Categories, Workflows, SLA Policies), and agent assignment controls in `RequestDetailPage`.

## Starting repository state

- Branch: `main` (Phase 07 pushed at commit `d850bf9`)
- Existing modules relevant to this phase: `identity`, `organisation`, `approvals`, `sla`, `frontend/src/app/AppShell.tsx`

## Scope completed

- [x] Added `UserAdminService`, `UserController` (`/api/v1/users` search, create, update with refresh token revocation on deactivation and audit events).
- [x] Added `OrganisationAdminService`, `DepartmentController` (`/api/v1/departments`), and updated `CategoryController` (`POST/PATCH /api/v1/categories` + `includeInactive` for `ADMIN`).
- [x] Added `WorkflowTemplateService` and `WorkflowTemplateController` (`/api/v1/workflows` auto-versioning and stage validation).
- [x] Added `AdminIntegrationTest`.
- [x] Implemented frontend `AdminPage` (`frontend/src/features/admin/`) and wired it into `AppShell`.
- [x] Added agent assignment selector in `RequestDetailPage` for `MANAGER` and `ADMIN`.
- [x] Added admin navigation/rendering test in `App.test.tsx`.

## Design decisions

- **Department-scoped user search for Managers:** `GET /api/v1/users` allows `MANAGER` to list users only within their own `departmentId` (for agent assignment dropdowns), while `ADMIN` can search across all departments and perform writes.
- **Immediate token revocation on deactivation:** `UserAdminService.update` revokes all active `RefreshToken` rows when `active` transitions from `true` to `false`.

## Files/modules changed

- `backend/src/main/java/com/opsflow/identity/domain/User.java`, `infrastructure/UserRepository.java`, `application/UserAdminService.java`, `api/...` (`UserResponse`, `CreateUserPayload`, `UpdateUserPayload`, `UserController`)
- `backend/src/main/java/com/opsflow/organisation/domain/RequestCategory.java`, `infrastructure/...`, `application/OrganisationAdminService.java`, `api/...` (`DepartmentResponse`, `CreateDepartmentPayload`, `UpdateDepartmentPayload`, `CreateCategoryPayload`, `UpdateCategoryPayload`, `CategoryResponse`, `DepartmentController`, `CategoryController`)
- `backend/src/main/java/com/opsflow/approvals/infrastructure/WorkflowDefinitionRepository.java`, `application/WorkflowTemplateService.java`, `api/...` (`WorkflowTemplateResponse`, `CreateWorkflowTemplatePayload`, `WorkflowTemplateController`)
- `backend/src/test/java/com/opsflow/admin/AdminIntegrationTest.java`
- `frontend/src/features/admin/api.ts`, `AdminPage.tsx`
- `frontend/src/features/requests/api.ts`, `RequestDetailPage.tsx`
- `frontend/src/app/AppShell.tsx`, `frontend/src/App.test.tsx`
- `docs/phase-reports/phase-08-plan.md`, `docs/phase-reports/phase-08-report.md`

## Database migrations

None in Phase 08 (uses `V1`–`V4` schema).

## API/UI changes

- Added `GET/POST /api/v1/users`, `PATCH /api/v1/users/{id}`.
- Added `GET/POST /api/v1/departments`, `PATCH /api/v1/departments/{id}`.
- Added `POST /api/v1/categories`, `PATCH /api/v1/categories/{id}`.
- Added `GET/POST /api/v1/workflows`.
- Added `AdminPage` and `RequestDetailPage` agent assignment control.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `Set-Location backend; .\mvnw.cmd -B test -Dtest=AccessPolicyTest` | Passed (exit 0) | Compiled 116 main + 12 test Java classes; `AccessPolicyTest` (3 unit tests) passed. |
| Full Testcontainers PostgreSQL suite (`.\mvnw.cmd -B test`) | Passed (exit 0) | Verified with Docker Desktop running in Phase 09 (`30` tests run, `0` failures, `0` errors, `0` skipped, including `AdminIntegrationTest`). |
| `Set-Location frontend; npm run typecheck` | Passed (exit 0) | `tsc -b --noEmit` with `strict: true`. |
| `Set-Location frontend; npm run lint` | Passed (exit 0) | `eslint .` (0 errors, 1 pre-existing warning in `AuthContext.tsx`). |
| `Set-Location frontend; npm run test` | Passed (exit 0) | Vitest: 1 file, 3 tests passed (`App.test.tsx`). |
| `Set-Location frontend; npm run build` | Passed (exit 0) | `tsc -b && vite build` succeeded. |

## Manual verification

- Verified `AdminPage` renders all 5 administration tabs and `AppShell` gates `Administration` to `ADMIN` in `App.test.tsx`.

## Security and data-integrity considerations

- `UserResponse` omits `passwordHash`.
- All admin write endpoints require `hasRole('ADMIN')` and record `AuditEvent` entries.

## Known limitations / deferred work

- Full PostgreSQL Testcontainers integration suite (including `AdminIntegrationTest`) must be run once Docker Desktop is started, prior to committing/pushing Phase 08.

## Documentation updated

- Added `docs/phase-reports/phase-08-plan.md` and `docs/phase-reports/phase-08-report.md`.

## Git status

Phase 07 is pushed (`d850bf9`); Phase 08 changes are in the local working tree awaiting Docker-backed backend integration test verification.

## Next phase recommendation

1. Start Docker Desktop and run `$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'; cd backend; .\mvnw.cmd -B test` to verify all backend integration tests pass, then commit/push Phase 08.
2. Proceed to **Phase 09 — End-to-end reliability and security hardening** (Playwright E2E, access test matrix, and reliability checks).
