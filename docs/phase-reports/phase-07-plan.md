# Phase 07 Plan — Audit and Reporting

## Current state

- Phases 00–06 are complete and pushed to `origin/main` (24 backend tests passing against PostgreSQL 16, frontend typecheck/lint/test/build passing).
- `audit_events` table and `AuditEvent` entity exist and are populated by `AuthService`, `ServiceRequestService`, `ApprovalWorkflowService`, and `SlaService`, but there is no `/api/v1/audit` search API, no `/api/v1/dashboard/*` reporting API, and no frontend Audit Log or Dashboard views.

## Objective

Expose append-only audit search/detail endpoints for administrators and real, persisted-data operational dashboards for all four roles (`REQUESTER`, `AGENT`, `MANAGER`, `ADMIN`) with documented calculation windows and denominators.

## Scope

### In scope

- `audit` module: `AuditEventSpecifications`, `AuditService`, `AuditController` (`GET /api/v1/audit` paginated & filtered, `GET /api/v1/audit/{id}`).
- `reporting` module: `ReportingService` (aggregate SQL/JPQL queries over `service_requests` and `request_approvals`) and `DashboardController` (`/api/v1/dashboard/requester`, `/agent`, `/manager`, `/admin`) with 30-day window and explicit SLA compliance denominator.
- Integration tests verifying audit search/detail RBAC and accurate persisted-data metrics across all 4 dashboard endpoints.
- Frontend `DashboardPage` (wired to `Overview`) and `AuditLogPage` (wired to `Audit Log` for `ADMIN`).

### Out of scope

- Admin CRUD pages for users/departments/categories/workflows/SLA policies (Phase 08).
- Playwright E2E suite (Phase 09).

## Acceptance criteria

- [ ] Audit events cannot be edited or deleted via any API endpoint.
- [ ] `/api/v1/audit` is paginated and restricted to `ADMIN`.
- [ ] All dashboard metrics are computed from persisted PostgreSQL records with documented 30-day window and denominator.
- [ ] All backend and frontend tests pass.
