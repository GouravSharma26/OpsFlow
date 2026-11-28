# Phase 06 Plan — SLA, Scheduler, and Notifications

## Current state

- Phases 00–05 are complete and verified (23 backend tests passing against PostgreSQL 16, frontend typecheck/lint/test/build passing).
- `outbox_events` table and `OutboxEvent` entity exist from Phase 02, and `ApprovalWorkflowService` already emits `APPROVAL_DECIDED` outbox events.
- `sla_policies`, `notifications`, SLA deadline calculation, scheduled overdue escalation, and the outbox publisher do not exist yet.

## Objective

Implement deterministic UTC calendar-time SLA deadline calculation at request submission, idempotent scheduled overdue escalation, a transactional outbox publisher with retry/backoff and mock email adapter, in-app notifications with read state, and frontend notification center + SLA visibility.

## Scope

### In scope

- Flyway `V4__sla_and_notifications.sql` (`sla_policies`, `notifications`, `service_requests.sla_escalated_at`, and default active SLA policies for `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`).
- `sla` module: `SlaPolicy`, `SlaPolicyRepository`, `SlaService` (deadline calculation at submission using UTC `Clock`, idempotent overdue scan, policy CRUD, overdue query), `SlaController` (`/api/v1/sla/overdue`, `/api/v1/sla/policies`).
- `notifications` module: `Notification`, `NotificationRepository`, `EmailSender`, `LoggingEmailSender`, `OutboxPublisher` (scheduled polling, retry with exponential backoff, sanitized `lastErrorCode`, `FAILED` terminal state after max attempts), `NotificationController` (`/api/v1/notifications`, `/read`, `/read-all`, `/api/v1/outbox/failed`).
- Integrate `SlaService.assignDeadlineOnSubmit` into `ServiceRequestService` on submission.
- Enable `@EnableScheduling` (configurable via `app.scheduling.enabled`).
- Unit & PostgreSQL integration tests for UTC SLA calculation, idempotent scheduler escalation, outbox delivery & retry without duplicate notifications, and notification recipient authorization.
- Frontend `NotificationsPage` and SLA due/escalated indicator in `RequestDetailPage`.

### Out of scope

- Business-hours calendars, holidays, and pause/resume SLA rules (explicitly out of scope for first release).
- Real external SMTP/email API integration.

## Acceptance criteria

- [ ] SLA calculations use UTC and injected `Clock`, starting at request submission.
- [ ] Repeated overdue scheduler runs do not create duplicate escalation events or notifications.
- [ ] Outbox publisher creates in-app notifications and retries failures without duplicating logical notifications.
- [ ] Users can list and mark only their own notifications as read (`403` for other users).
- [ ] All backend and frontend tests pass.
