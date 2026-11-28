# Phase 05 Plan — Approval Workflow Engine

## Current state

- Phases 00–04 are complete and verified (21 backend tests passing against PostgreSQL 16, frontend typecheck/lint/test/build passing).
- `ServiceRequest` transitions `DRAFT -> PENDING_APPROVAL` when `category.requiresApproval` is true, but `workflow_definitions`, `workflow_stages`, and `request_approvals` tables and approval decision APIs do not exist yet.

## Objective

Implement sequential multi-stage approval workflows with immutable request-specific approval snapshots materialized at submission, strict active-approver enforcement, self-approval prevention, transactional audit + outbox event emission, and frontend approval queue and timeline UI.

## Scope

### In scope

- Flyway `V3__approval_workflows.sql` (`workflow_definitions`, `workflow_stages`, `request_approvals`, and `service_requests.workflow_definition_id` FK).
- `approvals` module: `WorkflowDefinition`, `WorkflowStage`, `RequestApproval`, `ApprovalStatus`, `ApprovalDecision`, repositories, `ApprovalWorkflowService`, and `ApprovalController` (`/api/v1/approvals/pending`, `/api/v1/requests/{id}/approvals`, `/api/v1/requests/{id}/approvals/{approvalId}/decision`).
- Integrate `ApprovalWorkflowService` into `ServiceRequestService` on request submission so active workflow definitions are snapshotted into `request_approvals` and `workflow_definition_id` + `workflow_version` are persisted on `ServiceRequest`.
- Self-approval prevention, duplicate decision rejection (`409 APPROVAL_ALREADY_DECIDED`), non-active stage rejection, and out-of-order/unauthorized approver rejection (`403 FORBIDDEN`).
- Transactional `AuditEvent` + `OutboxEvent` creation on approval decision.
- Update `AccessPolicy.canViewRequest` so assigned approvers can view the request.
- Frontend `ApprovalsPage` and approval timeline in `RequestDetailPage`.
- Unit & PostgreSQL integration tests for multi-stage approval, rejection, self-approval, duplicate decision, template isolation (editing template does not alter in-flight requests), and unauthorized approver.

### Out of scope

- Admin UI for creating/editing workflow templates (Phase 08).
- Outbox background publisher and SLA escalation scheduler (Phase 06).

## Acceptance criteria

- [ ] `V3__approval_workflows.sql` applies cleanly and passes `ddl-auto: validate`.
- [ ] Only the active approver for the current pending stage can approve or reject.
- [ ] Duplicate decisions are rejected safely (`409`).
- [ ] A request cannot become `APPROVED` while any required stage is `PENDING` or `REJECTED`.
- [ ] Editing/deactivating a workflow template does not alter in-flight `request_approvals`.
- [ ] All backend and frontend tests pass.
