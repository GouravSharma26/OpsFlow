# System Architecture

## 1. Architectural decision

Use a **modular monolith**: one Spring Boot backend, one React frontend and one PostgreSQL database. The backend is organised by business capability with explicit boundaries. This keeps local development and deployment approachable while still demonstrating enterprise engineering practices.

Do not start with microservices. A single deployable application is sufficient for the expected portfolio scale. Extract a service only if measured load, team ownership or deployment independence justifies it.

## 2. High-level context

```text
[Browser: React + TypeScript]
          |
          | HTTPS / JSON / REST /api/v1
          v
[Spring Boot Application]
   | Identity & Access
   | Requests & Workflow
   | Approvals
   | SLA & Escalation
   | Notifications & Outbox
   | Audit & Reporting
          |
          v
[PostgreSQL: system of record]
          |
          +---- [Outbox poller / scheduled jobs]
          |              |
          |              +---- In-app notification records
          |              +---- Email adapter (mock/local initially)
          |
          +---- [Optional Redis]
                       Cache / rate-limit support only when justified
```

## 3. Backend module boundaries

Suggested package root: `com.opsflow`

```text
com.opsflow
├── OpsFlowApplication.java
├── common
│   ├── api              # shared response/error handling
│   ├── config           # framework configuration
│   ├── time             # Clock abstraction and UTC helpers
│   └── ids              # request-key generation abstraction
├── identity
│   ├── api
│   ├── application
│   ├── domain
│   └── infrastructure
├── organisation         # departments, teams and categories
├── requests             # service request lifecycle and comments
├── approvals            # workflow templates and request approval instances
├── sla                  # policies, deadline calculation and escalation
├── notifications        # in-app notifications and delivery adapters
├── audit                # append-only audit events
└── reporting            # query services and dashboard projections
```

Each module can contain `api`, `application`, `domain` and `infrastructure` packages where complexity warrants. Do not create empty layers for every trivial class. Cross-module access should be through application services or public domain interfaces, not direct repository coupling.

## 4. Layer responsibilities

- **API/controller:** HTTP contract, DTO binding, request validation and status codes. No business logic.
- **Application service:** orchestrates use cases and transaction boundaries.
- **Domain model/service:** enforces lifecycle, approval and SLA rules.
- **Repository:** persistence operations and query-specific projections.
- **Infrastructure:** database adapters, event delivery, email adapter, security integration and scheduled jobs.
- **Frontend feature modules:** pages, feature components, API client, types, query hooks and form schemas grouped by domain.

## 5. Transaction and event approach

Important operations must update domain state, create an audit event and create outbox events in the same database transaction. A background publisher then reads pending outbox rows and performs delivery.

Example: `approveRequest` transaction:

1. Load request and active approval step with necessary locking/version checks.
2. Check actor access and active-approver identity.
3. Reject if the step is not pending or the request is no longer awaiting approval.
4. Record approval decision.
5. Advance to next stage or mark the approval process complete.
6. Transition request if all approvals are complete.
7. Insert audit event and notification outbox event.
8. Commit.

The publisher processes outbox rows after commit. Delivery must tolerate retries. Use a unique deduplication key per logical notification/event and mark delivery state only after success. Document the retry and dead-letter/manual-recovery policy.

For an initial single-instance deployment, a database-backed poller is sufficient. If multiple backend instances are later run, implement safe claiming/locking of outbox rows and scheduled jobs; do not assume an in-memory scheduler provides distributed coordination.

## 6. Frontend architecture

Suggested structure:

```text
frontend/src
├── app                 # router, providers, app shell
├── components          # shared UI primitives
├── features
│   ├── auth
│   ├── requests
│   ├── approvals
│   ├── work-queue
│   ├── dashboard
│   ├── notifications
│   ├── administration
│   └── audit
├── lib                 # API client, formatters, config
└── styles
```

- Use TanStack Query (or an equivalent query cache) for server state.
- Keep API DTO types in a predictable location. Generate from OpenAPI if the workflow is stable; otherwise maintain typed client contracts and tests.
- Use React Hook Form plus a schema validator for multi-field forms if appropriate.
- Route guards improve navigation but must never replace backend authorisation.
- Prefer server-derived role and permission information over hard-coded role assumptions.
- Invalidate/update queries after mutations; do not leave stale request status visible.

## 7. Data access and query performance

- Use JPA for standard aggregate persistence and explicit SQL/projections for reporting queries where clearer or more efficient.
- Avoid fetching full entity graphs for dashboards.
- Paginate request, audit and notification lists.
- Add composite indexes based on actual filters and ordering; verify with `EXPLAIN ANALYZE` before claiming optimisation.
- Avoid returning large JSON audit payloads in normal list endpoints.
- Use optimistic locking (`version`) for concurrent request edits. Handle conflict as HTTP 409 with a stable error code.

## 8. API and error design

- Base path: `/api/v1`.
- JSON request/response bodies.
- OpenAPI/Swagger UI available in local/dev profile.
- Use Problem Details-compatible errors with fields such as `type`, `title`, `status`, `detail`, `instance`, plus stable `code` and field validation errors.
- Never expose exception class names, SQL messages, stack traces or credentials.
- Add request/correlation ID to logs and error responses.

## 9. Deployment topology

Initial reference deployment:

- Frontend static hosting (for example Vercel or equivalent).
- Spring Boot backend web service (for example Render or equivalent).
- Managed PostgreSQL (for example Neon or equivalent).
- Optional managed Redis only if enabled by a real feature.

Use environment-specific configuration. Restrict production CORS to the deployed frontend origin. Use TLS. Configure database backups and a migration strategy. Do not deploy until health checks, secrets, migrations, authentication and basic monitoring are verified.

## 10. Architecture decision records

Create ADRs when choosing or changing major decisions. The first decision is recorded in `adr/0001-modular-monolith.md`. Add new ADRs for authentication approach, workflow versioning, outbox delivery and deployment topology if implementation changes the approach.
