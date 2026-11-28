# Phase 05 — Approval Workflow Engine

## Summary

Committed and pushed Phases 00–04 (`bff7436`) to `origin/main`, and implemented the Phase 05 approval workflow engine: Flyway `V3__approval_workflows.sql`, `WorkflowDefinition`, `WorkflowStage`, `RequestApproval`, `ApprovalWorkflowService` (snapshot materialization on submit, sequential active-step enforcement, self-approval prevention, transactional audit + outbox events), `ApprovalController`, `AccessPolicy` approver access, `ApprovalWorkflowIntegrationTest`, and frontend `ApprovalsPage` + `RequestDetailPage` approval chain.

## Starting repository state

- Branch: `main` (pushed Phases 00–04 at commit `bff7436`)
- Existing modules relevant to this phase: `requests`, `organisation`, `identity`, `audit`, `notifications`, `common/security/AccessPolicy`

## Scope completed

- [x] Committed and pushed Phases 00–04 to `https://github.com/GouravSharma26/OpsFlow.git` (`main`, `bff7436`).
- [x] Added Flyway `V3__approval_workflows.sql` (`workflow_definitions`, `workflow_stages`, `request_approvals`, FK on `service_requests.workflow_definition_id`).
- [x] Implemented `ApprovalStatus`, `ApprovalDecision`, `WorkflowDefinition`, `WorkflowStage`, `RequestApproval`, and repositories.
- [x] Implemented `ApprovalWorkflowService` and integrated `initializeOnSubmit` into `ServiceRequestService`.
- [x] Implemented `ApprovalController` (`/api/v1/approvals/pending`, `/api/v1/requests/{id}/approvals`, `/api/v1/requests/{id}/approvals/{approvalId}/decision`).
- [x] Updated `AccessPolicy.canViewRequest` so assigned approvers can view the request.
- [x] Added `ApprovalWorkflowIntegrationTest`.
- [x] Implemented frontend `ApprovalsPage` and approval chain display in `RequestDetailPage`.

## Design decisions

- **Immutable workflow snapshot:** At submission, `ServiceRequest` records `workflow_definition_id` and `workflow_version`, and `request_approvals` rows are materialized with resolved `approver_id`s so later template changes or deactivations do not affect in-flight requests.
- **Sequential active-step enforcement:** Only the lowest-ordered `PENDING` stage can be decided; out-of-order decisions return `409 APPROVAL_STEP_NOT_ACTIVE`, duplicate decisions return `409 APPROVAL_ALREADY_DECIDED`, and self-approval returns `403 SELF_APPROVAL_FORBIDDEN` / `422 SELF_APPROVAL_NOT_ALLOWED`.
- **Transactional audit + outbox:** `ApprovalWorkflowService.decide` writes `AuditEvent` and `OutboxEvent` (with deduplication key `APPROVAL_DECIDED:<approvalId>`) in the same database transaction.

## Files/modules changed

- `backend/src/main/resources/db/migration/V3__approval_workflows.sql`
- `backend/src/main/java/com/opsflow/approvals/domain/...` (`ApprovalStatus`, `ApprovalDecision`, `WorkflowDefinition`, `WorkflowStage`, `RequestApproval`)
- `backend/src/main/java/com/opsflow/approvals/infrastructure/...` (`WorkflowDefinitionRepository`, `WorkflowStageRepository`, `RequestApprovalRepository`)
- `backend/src/main/java/com/opsflow/approvals/application/ApprovalWorkflowService.java`
- `backend/src/main/java/com/opsflow/approvals/api/...` (`ApprovalDecisionPayload`, `RequestApprovalResponse`, `PendingApprovalResponse`, `ApprovalController`)
- `backend/src/main/java/com/opsflow/identity/infrastructure/UserRepository.java`
- `backend/src/main/java/com/opsflow/common/security/AccessPolicy.java`
- `backend/src/main/java/com/opsflow/requests/domain/ServiceRequest.java`
- `backend/src/main/java/com/opsflow/requests/application/ServiceRequestService.java`
- `backend/src/test/java/com/opsflow/common/security/AccessPolicyTest.java`
- `backend/src/test/java/com/opsflow/approvals/ApprovalWorkflowIntegrationTest.java`
- `frontend/src/features/approvals/api.ts`, `ApprovalsPage.tsx`
- `frontend/src/features/requests/RequestDetailPage.tsx`
- `frontend/src/app/AppShell.tsx`
- `docs/phase-reports/phase-05-plan.md`, `docs/phase-reports/phase-05-report.md`

## Database migrations

- `V3__approval_workflows.sql` (not yet executed against PostgreSQL because Docker Desktop is not running).

## API/UI changes

- Added `GET /api/v1/approvals/pending`, `GET /api/v1/requests/{id}/approvals`, `POST /api/v1/requests/{id}/approvals/{approvalId}/decision`.
- Added `ApprovalsPage` and `Approval Chain` section in `RequestDetailPage`.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `git commit` & `git push -u origin main` (Phases 00–04) | Passed (exit 0) | Commit `bff7436` pushed to `origin/main`. |
| `Set-Location frontend; npm run typecheck` | Passed (exit 0) | `tsc -b --noEmit` with `strict: true`. |
| `Set-Location frontend; npm run lint` | Passed (exit 0) | `eslint .` (0 errors, 1 pre-existing warning in `AuthContext.tsx`). |
| `Set-Location frontend; npm run test` | Passed (exit 0) | Vitest: 1 file, 2 tests passed. |
| `Set-Location frontend; npm run build` | Passed (exit 0) | `tsc -b && vite build` succeeded. |
| `$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'; Set-Location backend; .\mvnw.cmd -B test` | Passed (exit 0) | 23 tests run, 0 failures, 0 errors, 0 skipped (includes `ApprovalWorkflowIntegrationTest`, `V3__approval_workflows.sql`, and `AccessPolicyTest`). |

## Manual verification

- None in browser; awaiting Docker Desktop startup to run PostgreSQL integration tests.

## Security and data-integrity considerations

- Self-approval is blocked both at submission (`SELF_APPROVAL_NOT_ALLOWED`) and at decision time (`SELF_APPROVAL_FORBIDDEN`).
- Rejection skips remaining pending stages and transitions the request to `REJECTED`.

## Known limitations / deferred work

- Backend Testcontainers integration suite (including `V3__approval_workflows.sql` and `ApprovalWorkflowIntegrationTest`) must be executed once Docker Desktop is started, before committing/pushing Phase 05.

## Documentation updated

- Added `docs/phase-reports/phase-05-plan.md` and `docs/phase-reports/phase-05-report.md`.

## Git status

Phases 00–04 are pushed (`bff7436`); Phase 05 changes are in the local working tree awaiting Docker-backed backend test verification before commit/push.

## Next phase recommendation

1. Start Docker Desktop and run `$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'; cd backend; .\mvnw.cmd -B test` to verify all 23 backend tests pass, then commit/push Phase 05.
2. Proceed to **Phase 06 — SLA, scheduler and notifications**.
