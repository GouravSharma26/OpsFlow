# Phase 06 — SLA, Scheduler, and Notifications

## Summary

Implemented Phase 06 SLA deadline calculation, idempotent scheduled overdue escalation, transactional outbox publisher with exponential backoff retry and mock email adapter, in-app notifications with read state, and frontend `NotificationsPage` + SLA due visibility.

## Starting repository state

- Branch: `main` (Phase 05 pushed at commit `bcaa56f`)
- Existing modules relevant to this phase: `requests`, `notifications` (`OutboxEvent`), `audit`, `common/time`

## Scope completed

- [x] Added Flyway `V4__sla_and_notifications.sql` (`sla_policies`, `notifications`, `service_requests.sla_escalated_at`, and default active SLA policies for `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`).
- [x] Implemented `SlaPolicy`, `SlaPolicyRepository`, `SlaService` (submission-time UTC deadline assignment, idempotent scheduled overdue scan, policy CRUD, scoped overdue query), and `SlaController`.
- [x] Integrated `SlaService.assignDeadlineOnSubmit` into `ServiceRequestService` on submission.
- [x] Implemented `Notification`, `NotificationRepository`, `EmailSender`, `LoggingEmailSender`, `NotificationService`, `OutboxPublisher` (per-event transaction, exponential backoff, max 5 attempts -> `FAILED`), and `NotificationController` (`/api/v1/notifications/**`, `/api/v1/outbox/failed`).
- [x] Added `SchedulingConfig` (`@EnableScheduling`, configurable via `app.scheduling.enabled`).
- [x] Added `SlaAndNotificationsIntegrationTest`.
- [x] Added frontend `NotificationsPage` (wired in `AppShell`) and `SLA Due` display in `RequestDetailPage`.

## Design decisions

- **SLA clock start:** Starts at request submission using UTC calendar minutes (`Clock.systemUTC()`).
- **Idempotent escalation:** `service_requests.sla_escalated_at` is set once on breach, and the outbox `deduplication_key` (`SLA_ESCALATED:<requestId>`) prevents duplicate escalation notifications.
- **Outbox retry & failure visibility:** Each outbox row is processed in its own `TransactionTemplate` transaction; failures increment `attemptCount`, schedule exponential backoff, record sanitized `lastErrorCode` (exception simple name only), and mark `FAILED` after 5 attempts for `ADMIN` inspection at `/api/v1/outbox/failed`.

## Files/modules changed

- `backend/src/main/resources/db/migration/V4__sla_and_notifications.sql`
- `backend/src/main/java/com/opsflow/common/config/SchedulingConfig.java`
- `backend/src/main/java/com/opsflow/requests/domain/ServiceRequest.java`
- `backend/src/main/java/com/opsflow/requests/infrastructure/ServiceRequestRepository.java`
- `backend/src/main/java/com/opsflow/requests/application/ServiceRequestService.java`
- `backend/src/main/java/com/opsflow/sla/domain/SlaPolicy.java`
- `backend/src/main/java/com/opsflow/sla/infrastructure/SlaPolicyRepository.java`
- `backend/src/main/java/com/opsflow/sla/application/SlaService.java`
- `backend/src/main/java/com/opsflow/sla/api/...` (`SlaPolicyResponse`, `CreateSlaPolicyPayload`, `UpdateSlaPolicyPayload`, `SlaController`)
- `backend/src/main/java/com/opsflow/notifications/domain/Notification.java`, `OutboxEvent.java`
- `backend/src/main/java/com/opsflow/notifications/infrastructure/NotificationRepository.java`, `OutboxEventRepository.java`
- `backend/src/main/java/com/opsflow/notifications/application/...` (`EmailSender`, `LoggingEmailSender`, `NotificationService`, `OutboxPublisher`)
- `backend/src/main/java/com/opsflow/notifications/api/...` (`NotificationResponse`, `OutboxEventResponse`, `NotificationController`)
- `backend/src/test/java/com/opsflow/sla/SlaAndNotificationsIntegrationTest.java`
- `frontend/src/features/notifications/api.ts`, `NotificationsPage.tsx`
- `frontend/src/features/requests/RequestDetailPage.tsx`
- `frontend/src/app/AppShell.tsx`
- `docs/phase-reports/phase-06-plan.md`, `docs/phase-reports/phase-06-report.md`

## Database migrations

- `V4__sla_and_notifications.sql`: Applied cleanly and validated by Hibernate `ddl-auto: validate` against PostgreSQL 16.

## API/UI changes

- Added `GET /api/v1/sla/overdue`, `GET/POST /api/v1/sla/policies`, `PATCH /api/v1/sla/policies/{id}`.
- Added `GET /api/v1/notifications`, `POST /api/v1/notifications/{id}/read`, `POST /api/v1/notifications/read-all`, `GET /api/v1/outbox/failed`.
- Added `Notifications` nav tab (`NotificationsPage`) and `SLA Due` display in `RequestDetailPage`.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'; Set-Location backend; .\mvnw.cmd -B test` | Passed (exit 0) | 24 tests run, 0 failures, 0 errors, 0 skipped (includes `SlaAndNotificationsIntegrationTest`). |
| `Set-Location frontend; npm run typecheck` | Passed (exit 0) | `tsc -b --noEmit` with `strict: true`. |
| `Set-Location frontend; npm run lint` | Passed (exit 0) | `eslint .` (0 errors, 1 pre-existing warning in `AuthContext.tsx`). |
| `Set-Location frontend; npm run test` | Passed (exit 0) | Vitest: 1 file, 2 tests passed. |
| `Set-Location frontend; npm run build` | Passed (exit 0) | `tsc -b && vite build` succeeded. |

## Manual verification

- Verified `SlaAndNotificationsIntegrationTest` confirms UTC deadline calculation, idempotent scheduler escalation, single notification delivery, and recipient-only read access.

## Security and data-integrity considerations

- Notification read endpoints enforce recipient ownership (`403 FORBIDDEN` for other users).
- Outbox failure metadata stores only exception class name (`lastErrorCode`), never stack traces or secrets.

## Known limitations / deferred work

- Email delivery uses `LoggingEmailSender` (local mock adapter).
- Audit search UI and role-specific operational dashboards are scheduled for Phase 07.

## Documentation updated

- Added `docs/phase-reports/phase-06-plan.md` and `docs/phase-reports/phase-06-report.md`.

## Git status

Committed and pushed Phase 06 to `origin/main`.

## Next phase recommendation

Proceed to **Phase 07 — Audit and reporting** (admin audit search API/UI, role-specific dashboard query services and charts/cards derived from persisted records, and query index verification).
