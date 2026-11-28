# Implementation Roadmap

## Working method

Implement in small, reviewable phases. Each phase begins with a plan and ends with a report. Preserve existing code. Do not start future-phase work early simply to make the demo appear larger.

Every phase report should include: objective, scope, architecture decisions, files changed, migrations, test commands/results, manual checks, known limitations and next phase.

## Phase 00 — Repository assessment (no application code)

**Goal:** Understand the current repository and establish a safe starting point.

Tasks:

- Inspect Git status, branch, files, manifests and installed tooling.
- Read all project docs.
- Identify existing code, reusable modules and missing setup.
- Create `docs/phase-reports/phase-00-repository-assessment.md`.
- Propose the exact Phase 1 plan.

Acceptance:

- No existing files overwritten.
- Assessment identifies current state and risks.
- No code or dependency changes made.

## Phase 01 — Scaffold and developer foundation

**Goal:** Create a reproducible monorepo and application skeleton.

Tasks:

- Backend Spring Boot application with Java 21 and Maven wrapper.
- Frontend React + TypeScript + Vite application.
- Docker Compose for PostgreSQL; optional Redis service only if a first-phase use case is approved.
- `.env.example`, `.gitignore`, editor-neutral formatting/lint setup.
- Basic `/actuator/health` liveness/readiness endpoints with safe configuration.
- Basic frontend shell and API base configuration.
- CI workflow for backend compile/test and frontend typecheck/build.

Acceptance:

- Fresh clone instructions work.
- Backend and frontend start locally.
- PostgreSQL starts with Docker Compose.
- Health endpoint reports status without exposing secrets.
- CI runs on a branch/PR.

## Phase 02 — Persistence and common API foundation

**Goal:** Establish reliable schema and API conventions.

Tasks:

- Flyway setup and first migrations for users, departments, categories, requests, comments, audit and outbox foundations as appropriate.
- JPA entities and repositories separated from API DTOs.
- Global validation and Problem Details error handling.
- UTC time abstraction (`Clock`) for deterministic tests.
- Request key generator using a concurrency-safe database strategy.
- Seed synthetic categories and demo identities in local/dev profile.

Acceptance:

- Migrations apply cleanly to empty PostgreSQL.
- No Hibernate schema auto-update in normal profiles.
- Unique/FK/check constraints tested.
- Validation errors return consistent structured responses.

## Phase 03 — Authentication and access control

**Goal:** Provide secure login and role-aware API protection.

Tasks:

- Implement the chosen authentication design and record its ADR.
- User, role, department and account-active logic.
- Password hashing and secure session/token lifecycle.
- `/auth/login`, `/auth/logout`, `/auth/me` and refresh endpoint if used.
- Backend method/resource-level access checks.
- Frontend sign-in, auth bootstrap and role-aware navigation.
- Security tests for unauthenticated, wrong-role, cross-user and deactivated-account access.

Acceptance:

- Credentials are never stored in plaintext.
- Tokens are not stored in localStorage/sessionStorage.
- Protected endpoints enforce permissions server-side.
- Users cannot access unrelated requests by guessing UUIDs.
- CORS and cookie settings are explicit per profile.

## Phase 04 — Core service request lifecycle

**Goal:** Implement request creation, listing, detail, assignment, comments and legal state changes.

Tasks:

- Request DTOs, domain model, application services and repository queries.
- Draft creation/edit and submission.
- Server-generated request keys.
- Request list filters, pagination and safe sorting.
- Request detail and timeline.
- Assignment/reassignment rules.
- Comment visibility rules (requester-visible vs internal if supported).
- Dedicated transition operations and optimistic locking.
- React request list, create form, detail and agent queue.

Acceptance:

- Core CRUD is role-scoped and tested.
- Arbitrary status patching is impossible.
- Resolution requires summary.
- Concurrency conflict is handled without lost update.
- Internal notes are not exposed to requesters.

## Phase 05 — Approval workflow engine

**Goal:** Support sequential approvals with request-specific workflow snapshots.

Tasks:

- Workflow definitions and ordered stages.
- Active workflow selection by category/priority using explicit rule precedence.
- Resolve approvers and materialise `request_approvals` at submission.
- Sequential approve/reject operations.
- Self-approval prevention.
- Approval queue and request approval timeline.
- Add audit and outbox events in the same transaction.
- Later in this phase or separate sub-phase: admin UI for creating/versioning workflow templates.

Acceptance:

- Only the active approver can decide a step.
- Duplicate decisions are rejected.
- A request cannot become APPROVED while a mandatory step is pending/rejected.
- Template edits do not change in-flight request approval chains.
- Approval rules have unit and integration tests.

## Phase 06 — SLA, scheduler and notifications

**Goal:** Calculate deadlines and provide reliable event-driven notifications.

Tasks:

- SLA policies for priorities.
- Define exact start point for SLA clock; recommend submission for the initial calendar-time policy.
- Calculate and persist due time.
- Scheduled overdue scan with idempotent escalation.
- Transactional outbox publisher and retry policy.
- In-app notifications and read state.
- Mock email adapter for local development; real provider remains optional.
- Operational visibility for failed outbox delivery.

Acceptance:

- SLA calculations use UTC and an injected Clock.
- Repeated scheduler execution does not duplicate escalation effects.
- Notifications are created only after successful transaction commit.
- Retry does not duplicate logical notifications.
- Scheduler and outbox behaviour is integration-tested.

## Phase 07 — Audit and reporting

**Goal:** Provide traceability and real operational analytics.

Tasks:

- Append-only audit events for significant actions.
- Admin audit search with filters and detail display.
- Role-specific dashboard query services.
- Definitions for SLA compliance, resolution time and backlog ageing.
- Database indexes validated against high-use queries.
- Charts/tables powered by API data.

Acceptance:

- Audit rows cannot be edited/deleted through normal API.
- Dashboard metrics are derived from persisted records.
- Time windows and calculation denominators are visible/documented.
- Reports are role- and department-scoped.
- No unbounded list endpoint.

## Phase 08 — Administration and UX completion

**Goal:** Complete the operator experience and configuration screens.

Tasks:

- Users, departments and categories admin pages.
- Workflow template administration with versioning if not completed earlier.
- SLA policy administration.
- Notification centre.
- Responsive and accessible UI pass.
- Consistent empty/loading/error/success states.
- Form and interaction tests.

Acceptance:

- No dead navigation or inert buttons.
- Configuration changes are validated and audited.
- Admin actions cannot bypass backend rules.
- Core flows work at desktop and narrow viewport widths.

## Phase 09 — End-to-end reliability and security hardening

**Goal:** Validate complete business journeys and close critical security gaps.

Tasks:

- Playwright end-to-end scenarios from `TEST_STRATEGY.md`.
- Cross-role and object-level access test matrix.
- Error handling and stale update recovery.
- Outbox/scheduler retry recovery tests.
- Dependency and secret scan integration where available.
- Structured logs and correlation IDs.
- Performance inspection for main list/report queries.
- Accessibility audit.

Acceptance:

- All critical acceptance journeys pass.
- No critical/high security issue remains unaddressed or undocumented.
- No known failing test is hidden or disabled just to pass CI.
- Build and tests are reproducible from a clean checkout.

## Phase 10 — Containerisation, CI/CD and deployment

**Goal:** Prepare a reproducible demo deployment.

Tasks:

- Production Dockerfile(s) with non-root runtime where practical.
- Docker Compose local full-stack profile.
- GitHub Actions workflow for tests and build artefacts.
- Configure hosting, database, CORS, secure cookies and secrets.
- Execute production migrations safely.
- Add liveness/readiness and basic operational log visibility.
- Seed demo data only through a controlled non-production process.
- Write deployment and rollback/runbook docs.

Acceptance:

- Deployment uses secrets, not committed credentials.
- TLS enabled and CORS restricted.
- Migration and health checks verified.
- Deployed frontend can complete the main request-to-resolution flow.
- Demo credentials and data are clearly labelled and not enabled in production by default.

## Optional Phase 11 — Stretch features (only after core is stable)

Potential options:

- Attachments with safe validation/storage.
- CSV export with role-based limits.
- Advanced search.
- Business-hours SLA calendars and pause/resume rules.
- Configurable escalation chains.
- AI-assisted request categorisation as an optional recommendation only; a human confirms and deterministic rules remain authoritative.
- Basic Redis caching/rate limiting if measurement justifies it.

Do not implement every stretch feature. Choose only features that improve the demo without weakening core quality.

## Prioritisation guidance

If time is constrained, prioritise Phases 1–7 and the critical E2E flow. It is better to have a dependable request → approval → assignment → resolution path with real tests than a wide set of incomplete screens.
