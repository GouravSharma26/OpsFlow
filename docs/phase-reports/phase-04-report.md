# Phase 04 — Core Service Request Lifecycle

## Summary

Implemented the Phase 04 core service request lifecycle across backend and frontend: domain state machine transitions and optimistic locking on `ServiceRequest`, role-scoped `JpaSpecificationExecutor` queries with allow-listed sorting and bounded pagination, `ServiceRequestService`, `/api/v1/requests/**`, `/api/v1/work-queue/**`, `/api/v1/categories`, and React UI pages (`RequestsPage`, `CreateRequestForm`, `RequestDetailPage`, `WorkQueuePage`) powered by TanStack Query.

## Starting repository state

- Branch: `main`
- Git status: Phases 01–03 files untracked in local working tree (no commits made)
- Existing modules relevant to this phase: `requests/domain`, `requests/infrastructure`, `organisation`, `identity`, `audit`, `common/security/AccessPolicy`

## Scope completed

- [x] Added named domain transition methods (`submit`, `assign`, `startProgress`, `waitForRequester`, `resumeProgress`, `resolve`, `close`, `reopen`, `cancel`) to `ServiceRequest`.
- [x] Added `PagedResponse<T>`, `TransitionAction`, `ServiceRequestSpecifications`, `ServiceRequestService`, `ServiceRequestController`, `WorkQueueController`, and `CategoryController`.
- [x] Enforced optimistic locking (`expectedVersion` -> `409 REQUEST_VERSION_CONFLICT`), non-blank `resolutionSummary` on `RESOLVE`, department/role eligibility on `assign`, and `INTERNAL` comment filtering for `REQUESTER`.
- [x] Added `ServiceRequestIntegrationTest` covering full lifecycle, cross-user 403, internal comment filtering, invalid assignee, stale version 409, and illegal transition 422.
- [x] Installed `@tanstack/react-query` and implemented `RequestsPage`, `CreateRequestForm`, `RequestDetailPage`, `WorkQueuePage`, and updated `AppShell.tsx` and `App.test.tsx`.

## Design decisions

- **Transition error status:** Illegal state transitions and missing resolution summaries return `422 Unprocessable Entity` (`INVALID_STATE_TRANSITION` / `RESOLUTION_SUMMARY_REQUIRED`), while version mismatches return `409 Conflict` (`REQUEST_VERSION_CONFLICT`).
- **Pre-Phase 05 approval routing:** Categories with `requiresApproval = true` transition `DRAFT -> PENDING_APPROVAL` on submit; full multi-stage `request_approvals` materialization and approver decisions will be added in Phase 05.

## Files/modules changed

- `backend/src/main/java/com/opsflow/common/api/PagedResponse.java`
- `backend/src/main/java/com/opsflow/organisation/api/CategoryResponse.java`, `CategoryController.java`
- `backend/src/main/java/com/opsflow/requests/domain/TransitionAction.java`, `ServiceRequest.java`
- `backend/src/main/java/com/opsflow/requests/infrastructure/ServiceRequestRepository.java`, `ServiceRequestSpecifications.java`
- `backend/src/main/java/com/opsflow/requests/application/ServiceRequestService.java`
- `backend/src/main/java/com/opsflow/requests/api/...` (`CreateServiceRequestPayload`, `UpdateDraftPayload`, `SubmitRequestPayload`, `AssignRequestPayload`, `TransitionRequestPayload`, `AddCommentPayload`, `ServiceRequestResponse`, `RequestCommentResponse`, `ServiceRequestController`, `WorkQueueController`)
- `backend/src/test/java/com/opsflow/requests/ServiceRequestIntegrationTest.java`
- `frontend/package.json`, `frontend/package-lock.json`, `frontend/src/main.tsx`, `frontend/src/app/AppShell.tsx`, `frontend/src/App.test.tsx`
- `frontend/src/features/requests/...` (`types.ts`, `api.ts`, `CreateRequestForm.tsx`, `RequestDetailPage.tsx`, `RequestsPage.tsx`, `WorkQueuePage.tsx`)
- `docs/phase-reports/phase-04-plan.md`, `docs/phase-reports/phase-04-report.md`

## Database migrations

None in Phase 04 (uses `V1` and `V2` schema).

## API/UI changes

- Added `GET /api/v1/categories`.
- Added `GET/POST /api/v1/requests`, `GET/PATCH /api/v1/requests/{id}`, `POST /api/v1/requests/{id}/submit`, `/assign`, `/transition`, `GET/POST /api/v1/requests/{id}/comments`.
- Added `GET /api/v1/work-queue/mine` and `GET /api/v1/work-queue/department`.
- Wired `My Requests` and `Work Queue` in `AppShell`.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'; Set-Location backend; .\mvnw.cmd -B test` | Passed (exit 0) | 21 tests run, 0 failures, 0 errors, 0 skipped (includes `ServiceRequestIntegrationTest`). |
| `Set-Location frontend; npm run typecheck` | Passed (exit 0) | `tsc -b --noEmit` with `strict: true`. |
| `Set-Location frontend; npm run lint` | Passed (exit 0) | `eslint .` (0 errors, 1 pre-existing warning in `AuthContext.tsx`). |
| `Set-Location frontend; npm run test` | Passed (exit 0) | Vitest: 1 file, 2 tests passed (`App.test.tsx`). |
| `Set-Location frontend; npm run build` | Passed (exit 0) | `tsc -b && vite build` succeeded. |

## Manual verification

- Verified `ServiceRequestIntegrationTest` exercises the full requester → manager assign → agent start → comments → resolve → close flow against PostgreSQL 16.

## Security and data-integrity considerations

- `ServiceRequestSpecifications.scopedToActor` enforces server-side role scoping on all list and queue queries.
- `INTERNAL` comments are filtered from `REQUESTER` reads and blocked on `REQUESTER` writes.
- Optimistic locking prevents lost updates on concurrent edits/transitions.

## Known limitations / deferred work

- Assignment UI dropdown in `RequestDetailPage` (listing eligible department agents via `/api/v1/users`) and workflow approval stages (`PENDING_APPROVAL -> APPROVED/REJECTED`) are deferred to Phases 05 and 08.

## Documentation updated

- Added `docs/phase-reports/phase-04-plan.md` and `docs/phase-reports/phase-04-report.md`.

## Git status

All Phase 01–04 files remain uncommitted in the local working tree on `main` (per `AGENTS.md`).

## Next phase recommendation

Proceed to **Phase 05 — Approval workflow engine** (`workflow_definitions`, `workflow_stages`, `request_approvals`, immutable workflow snapshots at submission, sequential approve/reject decisions, self-approval prevention, and approval queue UI).
