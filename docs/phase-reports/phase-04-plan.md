# Phase 04 Plan — Core Service Request Lifecycle

## Current state

- Phase 03 is complete: JWT + rotating `HttpOnly` refresh cookie auth (`/api/v1/auth/*`), `AccessPolicy`, `SignInForm`, and role-aware `AppShell` are implemented and verified.
- `ServiceRequest`, `RequestComment`, `RequestCategory`, and `AuditEvent` entities/repositories exist from Phase 02, but no request lifecycle services, REST endpoints, or frontend request pages exist yet.

## Objective

Implement the core service request lifecycle end-to-end: draft creation/editing, submission, server-generated `OPS-YYYY-NNNNN` keys, role-scoped paginated/filtered listing, assignment/reassignment, comment visibility (`REQUESTER_VISIBLE` vs `INTERNAL`), named state transitions with optimistic locking, and React UI pages for requests, detail, and work queues.

## Scope

### In scope

- Backend `ServiceRequest` domain transition methods enforcing `DATA_MODEL.md` transition matrix invariants.
- `ServiceRequestService` with transactional `AuditEvent` recording and `AccessPolicy` object-level authorization.
- `ServiceRequestController` (`/api/v1/requests/**`), `WorkQueueController` (`/api/v1/work-queue/mine`, `/department`), and `CategoryController` (`/api/v1/categories`).
- Allow-listed sorting, bounded pagination (`max 100`), and `PagedResponse<T>` matching `API_CONTRACT.md`.
- Optimistic locking check (`expectedVersion` -> `409 REQUEST_VERSION_CONFLICT`).
- Integration tests covering draft/submit, invalid transitions, resolution summary requirement, optimistic locking conflict, role-scoped list/detail access, assignment validation, and internal comment filtering.
- Frontend `@tanstack/react-query` integration, `RequestsPage`, `CreateRequestForm`, `RequestDetailPage`, `WorkQueuePage`, and Vitest interaction tests.

### Out of scope

- Multi-stage `workflow_definitions` / `request_approvals` engine (Phase 05).
- SLA deadline calculation, scheduled escalation, and outbox notifications (Phase 06).
- Admin CRUD for users/departments/categories (Phase 08).

## Modules / files expected to change

- `backend/src/main/java/com/opsflow/common/api/PagedResponse.java`
- `backend/src/main/java/com/opsflow/organisation/api/CategoryController.java`, `CategoryResponse.java`
- `backend/src/main/java/com/opsflow/requests/domain/ServiceRequest.java`, `TransitionAction.java`
- `backend/src/main/java/com/opsflow/requests/infrastructure/ServiceRequestRepository.java`, `ServiceRequestSpecifications.java`
- `backend/src/main/java/com/opsflow/requests/application/ServiceRequestService.java`
- `backend/src/main/java/com/opsflow/requests/api/...` (DTOs, `ServiceRequestController`, `WorkQueueController`)
- `backend/src/test/java/com/opsflow/requests/ServiceRequestIntegrationTest.java`
- `frontend/package.json`, `frontend/src/main.tsx`, `frontend/src/app/AppShell.tsx`
- `frontend/src/features/requests/...`
- `docs/phase-reports/phase-04-report.md`

## Acceptance criteria

- [ ] Core request CRUD, submission, assignment, and transitions are role-scoped and tested.
- [ ] Arbitrary status patching is impossible; illegal transitions fail with `422 INVALID_STATE_TRANSITION`.
- [ ] `RESOLVE` requires non-blank `resolutionSummary`.
- [ ] Stale `expectedVersion` fails with `409 REQUEST_VERSION_CONFLICT`.
- [ ] `INTERNAL` comments are never returned to or creatable by `REQUESTER`.
- [ ] All backend and frontend tests, typecheck, lint, and build pass.
