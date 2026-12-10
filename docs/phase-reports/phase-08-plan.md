# Phase 08 Plan — Administration and UX Completion

## Current state

- Phases 00–07 are complete and pushed to `origin/main` (25 backend tests passing against PostgreSQL 16, frontend typecheck/lint/test/build passing).
- `SLA` policy admin endpoints (`/api/v1/sla/policies`) exist from Phase 06, and `GET /api/v1/categories` exists from Phase 04, but admin CRUD for users, departments, categories, and workflow templates is not yet implemented, and the `Administration` nav tab is still a placeholder.

## Objective

Complete platform administration APIs and UI (users, departments, categories, versioned workflow templates, SLA policies) with server-side validation and audit logging, plus agent assignment UI in `RequestDetailPage`.

## Scope

### In scope

- **Users API (`identity/api/UserController`):** `GET /api/v1/users` (paginated, `ADMIN` or department-scoped `MANAGER`), `POST /api/v1/users` (`ADMIN`), `PATCH /api/v1/users/{id}` (`ADMIN`, revoking refresh tokens on deactivation), all audited.
- **Departments & Categories APIs (`organisation/api`):** `GET/POST/PATCH /api/v1/departments`, `POST/PATCH /api/v1/categories` (`ADMIN`-only writes, audited).
- **Workflow Templates API (`approvals/api/WorkflowTemplateController`):** `GET /api/v1/workflows`, `POST /api/v1/workflows` (`ADMIN`-only, auto-versioned, audited).
- **Integration tests:** `AdminIntegrationTest` covering user/department/category/workflow CRUD, deactivated user token revocation, and non-admin `403`.
- **Frontend:** `AdminPage` (Users, Departments, Categories, Workflows, SLA Policies tabs) wired in `AppShell`, plus Assign Agent control in `RequestDetailPage`, and frontend interaction tests.

### Out of scope

- Playwright E2E test suite (Phase 09).
- Production Dockerfiles & deployment runbooks (Phase 10).

## Acceptance criteria

- [ ] All admin write operations are restricted to `ADMIN`, validated server-side, and recorded in `audit_events`.
- [ ] Deactivating a user revokes their active refresh tokens immediately.
- [ ] `Administration` tab in `AppShell` provides working Users, Departments, Categories, Workflows, and SLA Policies management.
- [ ] All backend and frontend tests pass.
