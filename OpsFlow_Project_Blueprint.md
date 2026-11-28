---
title: "OpsFlow — Project Build Blueprint"
subtitle: "Antigravity implementation specification"
author: "Project specification"
date: "27 November 2026"
---

# Document purpose

This blueprint defines the product, architecture, data model, API surface, security controls, user experience, testing expectations and phased implementation plan for OpsFlow. It is intended to be used with the root `AGENTS.md` and `ANTIGRAVITY_START_HERE.md`. It is a specification, not evidence that the software has already been built.


# Product Requirements

## Product overview

**Product name:** OpsFlow  
**Product type:** Internal enterprise workflow and service request management platform  
**Primary objective:** Demonstrate end-to-end software engineering by building a reliable system for submitting, approving, assigning, tracking and analysing internal service requests.

OpsFlow models a common enterprise process: an employee raises a request; the request may require manager approval; an authorised agent fulfils it; the requester confirms or receives resolution; and administrators review service performance and audit history.

The system is a portfolio-grade simulation using synthetic data. It must not be represented as a deployed commercial HRMS or ITSM system.

## Problem statement

In many organisations, internal service requests arrive through disconnected email, chat and spreadsheets. This creates unclear ownership, inconsistent approvals, missed deadlines, weak traceability and limited operational reporting.

OpsFlow centralises the lifecycle and makes its key rules explicit: who can submit a request, who may approve it, who owns the work, which transitions are legal, when an SLA is breached, and how every important action is recorded.

## Goals and success measures

### Product goals

1. Provide role-specific experiences for requesters, agents, managers and administrators.
2. Enforce request lifecycle rules on the backend.
3. Support controlled assignment, approvals, SLA tracking, notifications and audit history.
4. Provide meaningful operational analytics derived from persisted records.
5. Demonstrate maintainable Java/Spring Boot, SQL, React/TypeScript, automated testing and deployment practices.

### Engineering goals

- Modular monolith with clear domain boundaries.
- PostgreSQL as the source of truth and Flyway-managed schema evolution.
- Versioned REST APIs and OpenAPI documentation.
- Object-level authorisation and server-side validation.
- Automated unit, integration, frontend and end-to-end tests.
- Reproducible local setup using Docker Compose.

### Measurable completion targets

- All critical request state transitions have positive and negative tests.
- All protected endpoints have role and resource-access tests.
- The primary requester-to-resolution journey works through the UI and API.
- No core screen relies on hard-coded operational metrics.
- Backend and frontend build successfully in CI.
- A new developer can start the application from documented instructions.

Do not invent throughput, latency, adoption, accuracy or user-satisfaction metrics. Performance targets may be added only after a load-test profile is defined and measured.

## Users and roles

### Requester

An employee who raises and tracks requests.

Can:

- Create and submit requests.
- View requests they created.
- Add comments to requests they are allowed to access.
- View approval progress and resolution details.
- Reopen a recently resolved request if policy permits.
- Confirm closure where that step is enabled.

Cannot:

- Assign work to other users.
- Approve their own request unless a documented exception is added later.
- Read another employee's private request by guessing an ID.
- Modify status fields directly.

### Agent

A service team member who handles assigned work.

Can:

- View the work queue available to their department/team.
- Accept or update requests assigned to them, subject to policy.
- Add work notes/comments.
- Move requests through permitted fulfilment states.
- Mark a request resolved with a resolution summary.

Cannot:

- Approve a request solely because they are its assignee unless a separate role grants approval.
- Change workflow definitions or global security configuration.
- Access unrelated departments unless granted.

### Manager

A manager who reviews requests and monitors a department.

Can:

- View requests within their authorised department scope.
- Approve or reject requests assigned to their approval step.
- Reassign within permitted scope if policy allows.
- View team-level service metrics.

Cannot:

- Approve a request for which they are not the active approver.
- Bypass mandatory approval steps.
- View unrestricted organisation-wide records unless also granted Admin.

### Administrator

An administrator who configures the platform and oversees operations.

Can:

- Manage users, departments and request categories.
- Configure workflow templates and SLA policies in the later configuration phase.
- View organisation-level queues, reports and audit history.
- Manage platform settings.

Admin actions must themselves be audited. Admin is not a reason to omit access checks or validation.

## Core domain concepts

- **Service request:** The main work item submitted by a requester.
- **Category:** A classification such as IT Access, Equipment, Facilities, Finance Operations or General Support. These are seed examples, not fixed production taxonomies.
- **Priority:** LOW, MEDIUM, HIGH or CRITICAL.
- **Status:** A server-controlled lifecycle state.
- **Assignment:** The current agent/owner responsible for fulfilment.
- **Approval instance:** A request-specific snapshot of the approval stages required at submission.
- **SLA policy:** A rule that determines the target response/resolution time for a priority or category.
- **Audit event:** An append-only record of a security- or business-significant action.
- **Outbox event:** A durable event record used to trigger downstream work after a database transaction commits.

## Request lifecycle

### Initial status model

`DRAFT → SUBMITTED → PENDING_APPROVAL → APPROVED → IN_PROGRESS → WAITING_FOR_REQUESTER → RESOLVED → CLOSED`

Additional outcomes:

- `REJECTED`: approval was rejected.
- `CANCELLED`: the requester or authorised operator cancelled the request before fulfilment reached a prohibited state.
- `REOPENED`: a resolved/closed request was reopened according to policy; it then returns to an allowed fulfilment state.

The exact transition matrix is specified in `DATA_MODEL.md` and must be implemented in a dedicated domain service/state machine. Do not let a client submit an arbitrary status.

### Transition principles

- A draft is visible only to its creator and authorised administrators.
- Submission validates required fields, snapshots the active workflow and creates approval instances if approval is required.
- Approval is sequential for the initial implementation. Only the active approver may decide the current step.
- Rejection records the approver, timestamp and reason.
- Once approvals are complete, a request becomes eligible for assignment/fulfilment.
- Only an authorised agent may begin work or resolve the request.
- Resolution requires a meaningful resolution summary.
- Reopening is permitted only under a defined policy and must be audited.
- Every transition is transactional and idempotent where practical.

## Functional requirements

### FR-01 Identity and access

- Users authenticate securely.
- Each user has an active status, a role or set of roles, and an optional department/team relationship.
- The backend enforces role and object-level access on every protected operation.
- Administrators can deactivate accounts; deactivated users cannot authenticate.

### FR-02 Request creation and tracking

- Requesters can create a draft, edit their own draft and submit it.
- A request requires a title, description, category and priority.
- A unique human-readable request key is generated server-side (for example `OPS-2026-00001`).
- Requesters can view a timeline of permitted activity.
- List views support pagination and safe filters for status, priority, category, assignee, department and date range.

### FR-03 Assignment and fulfilment

- Eligible agents can view their queue.
- Authorised agents/managers can assign or reassign a request.
- The application validates that the assignee is active and eligible for the request's department/team.
- Agents can add comments/work notes and transition the request through legal fulfilment states.
- Resolving a request requires a resolution summary.

### FR-04 Approval workflow

- A submitted request may require zero or more approval stages based on category and/or priority.
- Approval stages run sequentially in the initial version.
- The request stores the workflow definition ID and version used when submitted.
- Approval steps are materialised for the request so later changes to a template do not alter existing approvals.
- Only the active approver can approve/reject; each decision records actor, time and optional comment/reason.
- The system prevents the requester from approving their own request unless an explicitly configured policy allows it (default: disallow).

### FR-05 SLA and escalation

- A policy assigns a resolution target by priority. Initial SLA calculations use calendar time in UTC to keep implementation deterministic.
- The request stores its target due timestamp at the agreed lifecycle point (normally submission or approval completion; choose and document one rule before implementation).
- A scheduled process identifies overdue requests and records an escalation event.
- Escalation must be idempotent; repeated scheduler runs must not create duplicate active escalation notifications.
- Business calendars, holidays, pause/resume rules and multi-time-zone work schedules are out of scope for the first release.

### FR-06 Comments and notifications

- Users with access can add comments.
- Comment visibility must distinguish requester-visible comments from internal work notes if internal notes are supported.
- In-app notifications are persisted and can be marked read by their recipient.
- Email delivery is behind an adapter and may use a local/mock implementation first. Do not require an external email API for local development.
- Notifications are generated from committed events, not sent before the database transaction commits.

### FR-07 Audit history

- Important events include request created/submitted, assignment changed, approval decided, status transitioned, priority changed, SLA escalated, account deactivated and workflow/SLA configuration changed.
- Audit records include actor, action, entity type/ID, timestamp and a sanitised change summary.
- Audit events are append-only through the application. Avoid storing passwords, tokens, secret values or unnecessary personal data in the audit payload.

### FR-08 Dashboard and reports

- Requester dashboard: own open requests, requests awaiting their response and recently resolved requests.
- Agent dashboard: assigned queue, overdue work, priority breakdown and ageing.
- Manager dashboard: department queue, approval backlog and SLA compliance.
- Admin dashboard: organisation-level request volume, status/priority mix, average resolution time and SLA compliance.
- Every metric must have a documented calculation and time window. Empty states must be meaningful. Use real API data.

### FR-09 Configuration

- Administrators can manage users, departments and categories.
- Later phase: configure approval workflow templates and SLA policies with validation and versioning.
- Changes to workflow templates apply only to new requests unless an explicit migration operation is implemented.

## Non-functional requirements

- **Security:** backend-enforced RBAC and resource ownership, secure password hashing, input validation, safe errors and secrets management.
- **Reliability:** transactional updates, database constraints, idempotent background work and health endpoints.
- **Maintainability:** modular packages, DTOs, service-layer rules, migration scripts and architecture documentation.
- **Performance:** paginated reads, useful indexes, bounded queries and no N+1 behaviour on high-use list pages.
- **Accessibility:** semantic components, keyboard operation, visible focus and readable contrast.
- **Usability:** responsive layout, clear status labels, useful empty/loading/error states and confirmation for destructive actions.
- **Observability:** structured logs, correlation/request IDs, readiness/liveness endpoints and safe diagnostic information.

## Out of scope for the first release

- Real employee payroll, tax or HRMS records.
- External customer-facing ticket portals.
- Multi-tenant SaaS billing and tenant isolation.
- Microservices, Kubernetes, service mesh or Kafka-based distributed architecture.
- BPMN designer or arbitrary user-authored code execution.
- AI-generated decisions or autonomous approval. GenAI may be added only as a clearly optional assistant that never bypasses deterministic validation or approval rules.
- Complex business-hours calendars and international holiday rules.
- Real sensitive personal data.

## Demo seed data

Create synthetic demo accounts for each role and clearly document their credentials in local-only developer documentation or startup logs that are disabled in production. Prefer deterministic seed records and a reset script. Do not use real people, email addresses or personal data. Production seeds must never contain known default passwords.

## Product acceptance scenario

A complete demo must show:

1. A requester signs in and submits a high-priority equipment request.
2. The application validates input and creates a unique request key.
3. The applicable approval workflow is materialised and the request moves to `PENDING_APPROVAL`.
4. The authorised manager sees the approval in their queue and approves it with a comment.
5. The request becomes eligible for fulfilment and is assigned to an eligible agent.
6. The agent starts work, adds an internal work note if supported, and resolves the request with a summary.
7. The requester sees the resolution and the request can be closed under the defined closure policy.
8. The audit trail shows the sequence of actions with correct actors and timestamps.
9. Notifications are created once for the relevant events.
10. Dashboard metrics reflect the persisted request and do not rely on hard-coded values.

# System Architecture

## Architectural decision

Use a **modular monolith**: one Spring Boot backend, one React frontend and one PostgreSQL database. The backend is organised by business capability with explicit boundaries. This keeps local development and deployment approachable while still demonstrating enterprise engineering practices.

Do not start with microservices. A single deployable application is sufficient for the expected portfolio scale. Extract a service only if measured load, team ownership or deployment independence justifies it.

## High-level context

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

## Backend module boundaries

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

## Layer responsibilities

- **API/controller:** HTTP contract, DTO binding, request validation and status codes. No business logic.
- **Application service:** orchestrates use cases and transaction boundaries.
- **Domain model/service:** enforces lifecycle, approval and SLA rules.
- **Repository:** persistence operations and query-specific projections.
- **Infrastructure:** database adapters, event delivery, email adapter, security integration and scheduled jobs.
- **Frontend feature modules:** pages, feature components, API client, types, query hooks and form schemas grouped by domain.

## Transaction and event approach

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

## Frontend architecture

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

## Data access and query performance

- Use JPA for standard aggregate persistence and explicit SQL/projections for reporting queries where clearer or more efficient.
- Avoid fetching full entity graphs for dashboards.
- Paginate request, audit and notification lists.
- Add composite indexes based on actual filters and ordering; verify with `EXPLAIN ANALYZE` before claiming optimisation.
- Avoid returning large JSON audit payloads in normal list endpoints.
- Use optimistic locking (`version`) for concurrent request edits. Handle conflict as HTTP 409 with a stable error code.

## API and error design

- Base path: `/api/v1`.
- JSON request/response bodies.
- OpenAPI/Swagger UI available in local/dev profile.
- Use Problem Details-compatible errors with fields such as `type`, `title`, `status`, `detail`, `instance`, plus stable `code` and field validation errors.
- Never expose exception class names, SQL messages, stack traces or credentials.
- Add request/correlation ID to logs and error responses.

## Deployment topology

Initial reference deployment:

- Frontend static hosting (for example Vercel or equivalent).
- Spring Boot backend web service (for example Render or equivalent).
- Managed PostgreSQL (for example Neon or equivalent).
- Optional managed Redis only if enabled by a real feature.

Use environment-specific configuration. Restrict production CORS to the deployed frontend origin. Use TLS. Configure database backups and a migration strategy. Do not deploy until health checks, secrets, migrations, authentication and basic monitoring are verified.

## Architecture decision records

Create ADRs when choosing or changing major decisions. The first decision is recorded in `adr/0001-modular-monolith.md`. Add new ADRs for authentication approach, workflow versioning, outbox delivery and deployment topology if implementation changes the approach.

# Data Model

## Data modelling principles

- PostgreSQL is the system of record.
- Use UUID primary keys and UTC timestamps (`timestamptz`).
- Use Flyway migrations as the sole schema-evolution mechanism.
- Prefer normalised relational tables for mutable business data. Use JSONB only for bounded, sanitised audit/change metadata or carefully justified flexible configuration.
- Add foreign keys, uniqueness and check constraints for important invariants.
- Use optimistic locking for service requests and other concurrently edited aggregates.

## Core entities

### users

Suggested fields:

- `id UUID PK`
- `email VARCHAR UNIQUE NOT NULL` (normalised to lowercase)
- `password_hash VARCHAR NOT NULL`
- `display_name VARCHAR NOT NULL`
- `role VARCHAR NOT NULL` (initially REQUESTER, AGENT, MANAGER, ADMIN; later consider role table if multiple roles are needed)
- `department_id UUID NULL FK departments`
- `active BOOLEAN NOT NULL DEFAULT TRUE`
- `created_at`, `updated_at TIMESTAMPTZ NOT NULL`

Do not store plaintext passwords. A user can have one primary role initially to keep scope controlled. If the codebase later needs multiple roles, migrate explicitly to user-role join tables.

### departments

- `id UUID PK`
- `code VARCHAR UNIQUE NOT NULL`
- `name VARCHAR NOT NULL`
- `manager_user_id UUID NULL FK users`
- `active BOOLEAN NOT NULL DEFAULT TRUE`

Consider circular FK migration order carefully. The manager relationship may be added after both tables exist.

### request_categories

- `id UUID PK`
- `code VARCHAR UNIQUE NOT NULL`
- `name VARCHAR NOT NULL`
- `description TEXT NULL`
- `active BOOLEAN NOT NULL DEFAULT TRUE`
- `requires_approval BOOLEAN NOT NULL DEFAULT FALSE`

### service_requests

- `id UUID PK`
- `request_key VARCHAR UNIQUE NOT NULL` (human-readable key, generated server-side)
- `title VARCHAR(160) NOT NULL`
- `description TEXT NOT NULL`
- `category_id UUID NOT NULL FK request_categories`
- `priority VARCHAR NOT NULL` (LOW, MEDIUM, HIGH, CRITICAL)
- `status VARCHAR NOT NULL` (controlled enum)
- `requester_id UUID NOT NULL FK users`
- `assignee_id UUID NULL FK users`
- `department_id UUID NULL FK departments`
- `workflow_definition_id UUID NULL FK workflow_definitions`
- `workflow_version INTEGER NULL`
- `sla_due_at TIMESTAMPTZ NULL`
- `resolved_at TIMESTAMPTZ NULL`
- `closed_at TIMESTAMPTZ NULL`
- `resolution_summary TEXT NULL`
- `version BIGINT NOT NULL DEFAULT 0` (optimistic locking)
- `created_at`, `updated_at TIMESTAMPTZ NOT NULL`

Index candidates (validate against actual query patterns):

- `(requester_id, created_at DESC)`
- `(assignee_id, status, priority)`
- `(department_id, status, created_at DESC)`
- `(status, sla_due_at)` for escalation sweeps
- unique `(request_key)`

### request_comments

- `id UUID PK`
- `request_id UUID NOT NULL FK service_requests`
- `author_id UUID NOT NULL FK users`
- `body TEXT NOT NULL`
- `visibility VARCHAR NOT NULL` (REQUESTER_VISIBLE or INTERNAL)
- `created_at TIMESTAMPTZ NOT NULL`

Internal notes must not be returned to requesters. Enforce this in repository/query/service logic and test it.

### workflow_definitions

- `id UUID PK`
- `name VARCHAR NOT NULL`
- `category_id UUID NULL FK request_categories`
- `version INTEGER NOT NULL`
- `active BOOLEAN NOT NULL`
- `created_by UUID NOT NULL FK users`
- `created_at TIMESTAMPTZ NOT NULL`
- unique `(name, version)` or another documented versioning key

### workflow_stages

- `id UUID PK`
- `workflow_definition_id UUID NOT NULL FK workflow_definitions`
- `stage_order INTEGER NOT NULL`
- `approver_role VARCHAR NULL`
- `approver_user_id UUID NULL FK users`
- `required BOOLEAN NOT NULL DEFAULT TRUE`
- unique `(workflow_definition_id, stage_order)`

A stage must define a valid approver resolution rule. Keep initial rules simple: a named user or a role/department manager. Reject ambiguous configurations.

### request_approvals

- `id UUID PK`
- `request_id UUID NOT NULL FK service_requests`
- `stage_order INTEGER NOT NULL`
- `approver_id UUID NOT NULL FK users` (resolved when the request is submitted)
- `status VARCHAR NOT NULL` (PENDING, APPROVED, REJECTED, SKIPPED)
- `decision_comment TEXT NULL`
- `decided_at TIMESTAMPTZ NULL`
- `created_at TIMESTAMPTZ NOT NULL`
- unique `(request_id, stage_order)`

Resolve approvers and materialise steps at submission time. This protects existing requests from later template changes.

### sla_policies

- `id UUID PK`
- `name VARCHAR NOT NULL`
- `priority VARCHAR NOT NULL`
- `target_resolution_minutes INTEGER NOT NULL CHECK > 0`
- `escalate_after_minutes INTEGER NULL CHECK > 0`
- `active BOOLEAN NOT NULL DEFAULT TRUE`
- `created_at`, `updated_at`

Initial version uses calendar minutes. Avoid claiming business-hours SLA support until calendars are implemented.

### notifications

- `id UUID PK`
- `recipient_id UUID NOT NULL FK users`
- `type VARCHAR NOT NULL`
- `title VARCHAR NOT NULL`
- `body TEXT NOT NULL`
- `resource_type VARCHAR NULL`
- `resource_id UUID NULL`
- `read_at TIMESTAMPTZ NULL`
- `created_at TIMESTAMPTZ NOT NULL`

### outbox_events

- `id UUID PK`
- `event_type VARCHAR NOT NULL`
- `aggregate_type VARCHAR NOT NULL`
- `aggregate_id UUID NOT NULL`
- `deduplication_key VARCHAR UNIQUE NOT NULL`
- `payload JSONB NOT NULL` (no secrets; minimal necessary data)
- `status VARCHAR NOT NULL` (PENDING, PROCESSING, DELIVERED, FAILED)
- `attempt_count INTEGER NOT NULL DEFAULT 0`
- `available_at TIMESTAMPTZ NOT NULL`
- `created_at`, `processed_at` nullable
- `last_error_code VARCHAR NULL` (sanitised, not raw stack trace)

Document retry strategy, stale PROCESSING recovery and operational visibility. Do not create a dead-letter system more elaborate than the use case requires.

### audit_events

- `id UUID PK`
- `actor_id UUID NULL FK users` (NULL for system jobs)
- `action VARCHAR NOT NULL`
- `entity_type VARCHAR NOT NULL`
- `entity_id UUID NOT NULL`
- `summary VARCHAR NOT NULL`
- `changes JSONB NULL` (allow-listed and sanitised keys only)
- `correlation_id VARCHAR NULL`
- `created_at TIMESTAMPTZ NOT NULL`

Audit events are append-only at the application layer. Do not put passwords, access tokens, full request secrets or unnecessary personal information into `changes`.

## Relationships overview

```text
Department 1 ─── * Users
Department 1 ─── * Service Requests
User (requester) 1 ─── * Service Requests
User (assignee)  1 ─── * Service Requests
Category 1 ─── * Service Requests
Workflow Definition 1 ─── * Workflow Stages
Service Request 1 ─── * Request Approvals
Service Request 1 ─── * Request Comments
User 1 ─── * Notifications
User/System 1 ─── * Audit Events
```

## Request transition matrix

| Current state | Allowed next state | Actor / condition |
|---|---|---|
| DRAFT | SUBMITTED | Requester who owns draft; validation passes |
| DRAFT | CANCELLED | Requester who owns draft |
| SUBMITTED | PENDING_APPROVAL | System when required approval steps exist |
| SUBMITTED | APPROVED | System when no approval is required |
| PENDING_APPROVAL | APPROVED | System after all required steps approved |
| PENDING_APPROVAL | REJECTED | System after active approver rejects |
| APPROVED | IN_PROGRESS | Eligible assigned agent or authorised manager |
| APPROVED | CANCELLED | Requester/manager under cancellation policy |
| IN_PROGRESS | WAITING_FOR_REQUESTER | Assigned agent |
| WAITING_FOR_REQUESTER | IN_PROGRESS | Requester responds or agent resumes work |
| IN_PROGRESS | RESOLVED | Assigned agent; resolution summary required |
| RESOLVED | CLOSED | Requester or authorised policy action |
| RESOLVED | REOPENED | Requester/manager within reopening policy |
| CLOSED | REOPENED | Admin/manager only, if policy allows |
| REOPENED | IN_PROGRESS | Assigned agent/manager |

This is the initial policy. Implement transitions through named methods and tests. If product requirements change, update this matrix and the API contract together.

## State invariants

- `request_key` is unique and immutable.
- `requester_id` cannot be changed after submission.
- `status` is changed only by a validated transition operation.
- `version` increments on updates and detects concurrent writes.
- `RESOLVED` requires `resolution_summary` and `resolved_at`.
- `CLOSED` requires `closed_at`.
- `PENDING_APPROVAL` requires at least one pending approval step.
- `APPROVED` cannot be reached while a required approval remains pending or rejected.
- Only the active approval step can be decided.
- Internal comments never appear in requester-visible APIs.
- SLA timestamps are stored in UTC; client formatting uses the user's locale.

## Request key generation

Use a database-safe approach such as a sequence-backed number combined with year prefix, or a dedicated counter table locked transactionally. Do not generate keys using `count(*) + 1`, because concurrent submissions can collide. The key may be `OPS-YYYY-NNNNN`; handle rollover and uniqueness at the database layer.

## Migrations and seeding

- Use Flyway `V1__...sql`, `V2__...sql`, etc.
- Migrations must be deterministic and safe for a fresh database.
- Do not edit an already-applied migration; create a new migration.
- Seed categories, SLA policies and synthetic demo identities using an explicit local/dev profile or repeatable seed script.
- Production must not start with publicly known credentials.

# Api Contract

This document defines the initial API shape. The exact DTO fields may be refined during implementation, but the resource boundaries, authorisation rules and lifecycle semantics must remain consistent. Keep OpenAPI and this document synchronised.

## Conventions

- Base path: `/api/v1`
- Content type: `application/json`
- Authentication: secure bearer access token or session mechanism selected in the security ADR; refresh credentials must not be exposed to JavaScript.
- Time: ISO 8601 timestamps in UTC.
- IDs: UUID strings.
- Pagination: `page` (zero-based) and `size` (bounded, default 20, max 100).
- Sort: allow-listed fields only, e.g. `sort=createdAt,desc`.
- Errors: Problem Details-compatible body with `status`, `title`, `detail`, `instance`, stable `code`, and optional `fieldErrors`.

Example error:

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "The request was updated by another user.",
  "instance": "/api/v1/requests/7...",
  "code": "REQUEST_VERSION_CONFLICT"
}
```

Do not include stack traces or database errors in responses.

## Authentication

| Method | Path | Purpose | Access |
|---|---|---|---|
| POST | `/auth/login` | Authenticate user | Public, rate-limited |
| POST | `/auth/refresh` | Rotate refresh credential | Refresh credential + CSRF protection |
| POST | `/auth/logout` | Revoke refresh credential/session | Authenticated |
| GET | `/auth/me` | Current user and effective permissions | Authenticated |

Use only one selected auth design; document it in an ADR. Suggested design: short-lived access token held in frontend memory, refresh token in a Secure/HttpOnly/SameSite cookie, rotation and revocation server-side, CSRF token protection on refresh/logout. Never place tokens in localStorage.

## Users and organisation

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/users` | Paginated user search | ADMIN; scoped manager access if required |
| POST | `/users` | Create/deactivate or invite a user | ADMIN |
| GET | `/users/{id}` | User detail | ADMIN or authorised manager; limited profile for collaborators |
| PATCH | `/users/{id}` | Update profile, role or active state | ADMIN with audit |
| GET | `/departments` | List departments | Authenticated, scope-limited |
| POST | `/departments` | Create department | ADMIN |
| PATCH | `/departments/{id}` | Update department | ADMIN |
| GET | `/categories` | List active categories | Authenticated |
| POST | `/categories` | Create category | ADMIN |
| PATCH | `/categories/{id}` | Update category | ADMIN |

Avoid exposing password hashes or security metadata in user DTOs.

## Service requests

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/requests` | Paginated, filtered request list | Authenticated; server applies scope |
| POST | `/requests` | Create a draft or submit directly | REQUESTER or authorised role |
| GET | `/requests/{id}` | Request detail and visible timeline | Owner, assigned agent, active approver, scoped manager, ADMIN |
| PATCH | `/requests/{id}` | Edit allowed draft fields only | Request owner while DRAFT |
| POST | `/requests/{id}/submit` | Submit request | Owner while DRAFT |
| POST | `/requests/{id}/assign` | Assign/reassign | MANAGER/ADMIN or permitted queue lead |
| POST | `/requests/{id}/transition` | Named transition command | Role and state-specific |
| GET | `/requests/{id}/comments` | List visible comments | Same resource access; visibility filtered |
| POST | `/requests/{id}/comments` | Add comment/work note | Same resource access; visibility permission checked |

Example create body:

```json
{
  "title": "Laptop replacement request",
  "description": "The assigned laptop no longer starts reliably.",
  "categoryId": "00000000-0000-0000-0000-000000000001",
  "priority": "HIGH"
}
```

The server derives requester identity from the authenticated principal. Do not accept `requesterId`, `status`, `requestKey`, approval state or audit fields from the client.

Example transition command:

```json
{
  "action": "RESOLVE",
  "resolutionSummary": "Replacement laptop issued and asset record updated.",
  "expectedVersion": 4
}
```

Use explicit request DTOs per action if a generic command becomes difficult to validate. Do not build an arbitrary status update endpoint.

## Approvals

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/approvals/pending` | Current user's pending approvals | Authenticated; only assigned active steps |
| GET | `/requests/{id}/approvals` | Request approval history | Resource access; internal details filtered |
| POST | `/requests/{id}/approvals/{approvalId}/decision` | Approve/reject active step | Exact assigned approver only |

Decision body:

```json
{
  "decision": "APPROVE",
  "comment": "Request meets department policy."
}
```

A second decision on the same step must fail safely (409 or 422 based on documented convention). A user must not decide an approval belonging to another user.

## SLA and queues

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/work-queue/mine` | Current agent's assigned queue | AGENT/MANAGER/ADMIN |
| GET | `/work-queue/department` | Department queue | MANAGER/ADMIN; scoped |
| GET | `/sla/overdue` | Overdue requests | MANAGER/ADMIN; scoped |
| GET | `/sla/policies` | List policies | ADMIN |
| POST | `/sla/policies` | Create policy | ADMIN |
| PATCH | `/sla/policies/{id}` | Update/deactivate policy | ADMIN |

## Notifications and audit

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/notifications` | Current user's notifications | Authenticated; own records only |
| POST | `/notifications/{id}/read` | Mark own notification read | Recipient only |
| POST | `/notifications/read-all` | Mark own notifications read | Authenticated |
| GET | `/audit` | Search audit history | ADMIN; scoped manager view if approved |
| GET | `/audit/{id}` | Audit detail | ADMIN or authorised auditor |

Do not allow editing or deleting audit events through standard APIs.

## Dashboard endpoints

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/dashboard/requester` | My request summary | REQUESTER and other authenticated users for own summary |
| GET | `/dashboard/agent` | Assigned queue metrics | AGENT/MANAGER/ADMIN |
| GET | `/dashboard/manager` | Department approval/SLA metrics | MANAGER/ADMIN; scoped |
| GET | `/dashboard/admin` | Organisation-level metrics | ADMIN |

Metrics must include the time window and denominator where relevant. For example, SLA compliance should disclose whether it is calculated over resolved requests in a period or all requests due in a period. Keep calculation definitions in `docs/PRODUCT_REQUIREMENTS.md` or a reporting note.

## Health endpoints

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/actuator/health/liveness` | Process liveness | Public or platform-only |
| GET | `/actuator/health/readiness` | Dependency readiness | Public or platform-only |

Do not disclose sensitive environment/configuration information from actuator endpoints.

## Filtering and response shape

Collection response example:

```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalItems": 0,
  "totalPages": 0
}
```

Filters should be explicit and validated. The server must apply role-based scoping before returning results; a frontend-supplied department or requester filter must never expand the caller's permissions.

## API acceptance checks

- Unauthenticated requests to protected endpoints return 401.
- Authenticated users without permission receive 403, or 404 when hiding resource existence is the chosen policy.
- Resource IDs cannot be used to read or modify another user's restricted request.
- Invalid state transitions fail without partial writes.
- Stale `expectedVersion` fails with a conflict and does not overwrite another update.
- Request validation errors identify invalid fields without exposing internals.
- Pagination size cannot exceed the configured maximum.
- Internal comments are never returned to requesters.

# Security And Governance

## Security objectives

OpsFlow must demonstrate secure-by-default engineering for an internal enterprise application. Security is enforced at the backend and database boundaries; hiding a button in the frontend is not authorisation.

## Authentication

Choose and document one authentication mechanism before implementation. Recommended portfolio approach:

- Short-lived access token (around 10–15 minutes) held in frontend memory only.
- Refresh token stored in a Secure, HttpOnly, SameSite cookie in production.
- Refresh-token rotation and server-side revocation, with only a cryptographic hash stored in the database.
- CSRF protection for cookie-authenticated refresh/logout endpoints.
- Logout revokes the current refresh token/session and clears the cookie.
- Passwords are stored using a strong adaptive one-way password hash supported by Spring Security.

If session-based Spring Security is selected instead, use Secure/HttpOnly/SameSite cookies and CSRF protection. Do not combine competing approaches casually. Record the decision in an ADR.

## Authorisation model

Use role checks plus resource-level checks.

| Role | Default scope |
|---|---|
| REQUESTER | Own requests; permitted comments and closure actions |
| AGENT | Assigned requests and authorised department work queue |
| MANAGER | Requests and approval queues in managed department scope |
| ADMIN | Organisation-wide platform administration and reporting |

Rules:

- Derive the acting user from the authenticated principal, never from a client-provided actor ID.
- Validate object access on every read and write operation.
- Approvals are restricted to the exact active approver resolved for the step.
- An assignee cannot gain approval authority from assignment alone.
- Prevent self-approval by default.
- Deactivated users cannot authenticate or perform actions.
- Audit all security-sensitive administration and business actions.

## Input and application security

- Validate all request DTOs and enforce domain rules independently of DTO validation.
- Use parameterised queries and safe ORM query APIs.
- Encode untrusted content on output; never render request descriptions/comments as raw HTML.
- Restrict CORS to expected frontend origins.
- Use HTTPS in deployed environments.
- Add login rate limiting and sensible request-size limits.
- Keep dependency versions maintained; run dependency vulnerability checks in CI where practical.
- Do not reveal stack traces, class names, SQL exceptions, server paths or secrets in client responses.
- Use secure headers appropriate to the deployment.
- Protect file upload endpoints if added: size limits, allow-listed MIME types, content inspection, generated storage names and no executable content.

## Secrets and configuration

- Provide `.env.example` with placeholders only.
- Ignore `.env`, private keys, local database files, tokens and credentials.
- Keep separate local/test/production configuration profiles.
- Use managed secret storage for deployment.
- Never hard-code real provider API keys or default production passwords.
- Sanitize logs and error records; do not log passwords, auth headers, refresh tokens or full sensitive request bodies.

## Audit governance

Capture at least:

- Authentication success/failure summary where appropriate (never credentials).
- User activation/deactivation and role/department changes.
- Request creation, submission, assignment, priority change, state transition and resolution.
- Approval/rejection decisions.
- Workflow and SLA policy changes.
- SLA escalation events.

Audit record guidelines:

- Store actor, action, entity, timestamp and safe change summary.
- Use a correlation/request ID to connect events to service logs.
- Make records append-only through the application.
- Restrict audit search to appropriate roles.
- Do not store secrets or excessive personal data in audit JSON.
- Define retention as a configurable deployment policy; do not silently delete audit history.

## Privacy and synthetic data

- Use fictional names and reserved/example email domains in seeded data.
- Do not copy real employee records, contact details or company information into the demo.
- Collect only fields necessary for the workflows.
- Document the purpose of fields and avoid unnecessary sensitive attributes.
- Make demo credentials local-only and force password changes or disable demo users in production profiles.

## Operational readiness

Before describing a deployment as production-ready, verify:

- TLS and secure cookie settings.
- Database backup and restore procedure.
- Secret rotation process.
- Liveness and readiness checks.
- Structured logging and request correlation.
- Error monitoring and outbox failure visibility.
- Database migration/rollback strategy.
- Access-control and security regression tests.

A successful local demo is not equivalent to a production security certification. State limitations accurately.

# Ui Ux Spec

## Visual direction

Build a calm, credible enterprise operations console. It should look like a product used by an internal service team, not a generic AI-generated admin template.

Design direction:

- Light neutral canvas with a restrained navy/blue primary colour and semantic status colours.
- Strong typography hierarchy, consistent spacing and compact but readable tables.
- Minimal shadows and borders; avoid unnecessary gradients, glassmorphism and large rounded cards everywhere.
- Use consistent icons from one library; do not use emoji as interface icons.
- Use real operational data and meaningful sample seed data.
- Desktop-first for operations tables, but responsive on tablet/mobile.

## Application shell

- Left sidebar navigation with role-aware items.
- Top bar with page title/breadcrumb, global search only if functional, notifications and user menu.
- Main content region with consistent max-width and spacing.
- Optional contextual panel for request details and timeline.
- Clear active navigation state.

Navigation by role:

| Role | Main navigation |
|---|---|
| REQUESTER | My Dashboard, My Requests, New Request, Notifications |
| AGENT | Work Queue, Assigned to Me, Requests, Notifications |
| MANAGER | Team Queue, Pending Approvals, SLA Overview, Reports |
| ADMIN | Overview, Requests, Users, Departments, Categories, Workflows, SLA Policies, Audit Log |

A user's navigation is derived from server-returned permissions/role. Hiding links does not replace API security.

## Required screens

### Authentication

- Sign-in form with email and password.
- Validation and generic authentication error messaging.
- Loading and disabled-submit states.
- No public self-registration unless explicitly added to the product scope.

### Role dashboard

- 3–5 meaningful summary metrics.
- One relevant queue or recent-activity section.
- One chart only when it communicates a useful trend or breakdown.
- Clear time window and empty state.
- All values from the API; no hard-coded dashboard metrics.

### Request list

- Table with request key, title, category, priority, status, requester, assignee and last-updated time as allowed by role.
- Filters for status, priority, category, date and assignment.
- Search by request key/title.
- Pagination with bounded page size.
- Row action menu only for operations the user is authorised to perform.
- Loading skeleton, empty result, error and retry states.

### Create request

- Title, description, category and priority.
- Inline validation and field-level errors.
- Clear save draft/submit actions if drafts are supported.
- Confirmation after submission including request key.

### Request detail

- Summary header with key, status, priority and category.
- Request description and requester information within permission scope.
- Assignment information and SLA due time.
- Timeline of status/approval events.
- Comments with clear distinction between requester-visible comments and internal work notes.
- Context-specific action panel (approve, assign, start work, request information, resolve, close, reopen).
- Confirmations for reject, cancel, close and reopen operations.

### Approval queue

- Requests awaiting the current user's decision only.
- Show requester, title, category, priority, submitted time and approval context.
- Approve and reject actions with optional comment/reason.
- Block duplicate decision submissions and show stale-state conflicts clearly.

### Agent work queue

- Assigned and department queues within permitted scope.
- Filters for priority, status and SLA ageing.
- Quick access to detail and allowed work transitions.

### Administration

- User and department management.
- Category configuration.
- Later phase: workflow templates and SLA policy configuration.
- Audit log with filters and detail view.
- Confirmation for deactivation and configuration changes.

## Components and interaction patterns

- Reusable `StatusBadge`, `PriorityBadge`, `DataTable`, `EmptyState`, `ErrorState`, `ConfirmDialog`, `FormField`, `PageHeader`, `Timeline` and `MetricCard` components.
- Status colours must be consistent and labelled with text; never rely on colour alone.
- Forms preserve user-entered data after recoverable errors.
- Mutations show progress and prevent accidental duplicate clicks.
- Use toast/snackbar for brief confirmation only; keep important errors visible near the form or action.
- Use accessible dialogs with focus management and Escape behaviour.

## Accessibility and responsiveness

- Semantic landmarks, headings and buttons.
- Keyboard navigation for menus, tabs, dialogs and tables.
- Visible focus indicators.
- Form labels and associated error messages.
- Adequate contrast and minimum comfortable touch targets.
- Responsive table strategy: horizontal scroll or prioritised columns; do not hide critical actions with no alternative.

## UX anti-patterns to avoid

- Fake KPI values or charts.
- Every section rendered as a card.
- Oversized headings that waste viewport space.
- Excessive animation or gradient backgrounds.
- Decorative buttons with no working action.
- Dead navigation items.
- Placeholder text presented as implemented features.
- Frontend-only permission enforcement.
- Long unfiltered tables without pagination.

# Test Strategy

## Quality objective

Tests must verify business rules, authorisation, persistence behaviour and complete user journeys. A green build with only shallow controller tests is not sufficient.

## Backend test layers

### Unit tests

Use JUnit 5 and Mockito where mocking is useful. Test pure domain/application logic without Spring context when practical.

Must cover:

- Legal and illegal request state transitions.
- Approval sequencing and rejection behaviour.
- Self-approval prohibition.
- Approver identity and pending-step checks.
- Resolution summary requirement.
- SLA due-time calculations.
- Role/resource access decisions.
- Request-key generation edge cases.
- Outbox deduplication/retry decisions.

### Integration tests

Use Spring Boot test support and Testcontainers with PostgreSQL for persistence-sensitive behaviour.

Must cover:

- Flyway migrations on a clean database.
- Unique constraints, foreign keys and optimistic locking.
- Repository filtering/pagination and department scoping.
- Transaction rollback when a request operation fails.
- Request + audit + outbox records committed atomically.
- No internal comment leakage to requester APIs.
- Approval decision persistence and concurrency behaviour.
- Security rules for 401, 403/404 and cross-user access attempts.

### API tests

Verify request validation, response DTOs, HTTP status codes, error structure, role checks and pagination bounds. Never assert only that an endpoint returns 200; assert data and side effects.

## Frontend tests

Use Vitest and React Testing Library or equivalent.

Must cover:

- Login validation and auth state.
- Role-aware navigation.
- Request form validation and submission.
- Request list filters/pagination.
- Request detail actions based on permissions.
- Approval decision confirmation and duplicate-submit prevention.
- Error, loading and empty states.
- Internal-note UI visibility according to role.

## End-to-end tests

Use Playwright or equivalent for at least these journeys:

1. Requester submits a request requiring approval.
2. Manager approves; request moves to the next legal state.
3. Agent accepts/starts work and resolves with a summary.
4. Requester views resolution and closes/reopens according to policy.
5. Unauthorized user attempts to open another request and is denied.
6. An approver attempts to decide a step assigned to another user and is denied.
7. A duplicate approval or stale update is rejected safely.
8. An overdue request is escalated once, even when the scheduler runs repeatedly.

## Test data

- Use deterministic synthetic records.
- Build fixtures through builders/factories rather than duplicating large raw JSON objects.
- Keep tests independent and clean up state.
- Never depend on production services or real provider credentials.
- Provide a controlled demo seed profile separate from test fixtures.

## CI checks

Backend:

- Maven wrapper validation/build.
- Unit and integration tests.
- Static analysis/format check where configured.

Frontend:

- Package lock consistency.
- TypeScript type check.
- Lint.
- Unit/component tests.
- Production build.

Repository:

- Secret scan or equivalent check where available.
- Docker image build after containerisation phase.
- Migration verification against a clean PostgreSQL service/container.

## Completion reporting

For each phase, report exact test commands and outcomes. Separate:

- Automated tests executed and passed.
- Tests not run and why.
- Manual checks performed.
- Known gaps.

Do not fabricate test counts, coverage percentages, load numbers or security claims. If a test was skipped, say so.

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

# Definition Of Done

A feature or phase is complete only when the applicable checks below are met.

## Business behaviour

- Requirements and user roles are documented.
- Success, validation failure and permission-denied behaviour are defined.
- State transitions are explicit and enforced on the backend.
- No fake data is presented as live persisted data.

## Backend

- Controllers are thin and use validated DTOs.
- Business rules live in domain/application services.
- Transaction boundaries are explicit.
- Database constraints and migrations are present where applicable.
- Errors use the common Problem Details format.
- API contract/OpenAPI is updated.
- Object-level authorisation is tested.

## Frontend

- Responsive page and reusable components are implemented.
- Loading, empty, error and success states are present.
- Forms have labels, validation and clear feedback.
- Buttons and navigation perform real actions.
- Keyboard and focus behaviour are usable.
- Backend permissions are not assumed from frontend visibility.

## Testing

- Domain unit tests cover positive and negative paths.
- Persistence/API integration tests cover affected data and security behaviour.
- Frontend tests cover user interactions.
- E2E test updated for changed core journeys where applicable.
- All executed checks and skipped checks are reported accurately.

## Documentation and delivery

- README/setup docs are updated.
- Architecture, data model, API and security docs are updated if changed.
- Phase plan and report are present.
- `git diff` and `git status` reviewed.
- No secrets, generated build artefacts or unintended files are included.
- No commit/push/deploy was performed without explicit authorisation.

A feature is not done merely because the UI renders or the API compiles.

# Resume Evidence

This file protects the accuracy of future resume statements. It is a checklist, not a claim that the project is already implemented.

## Potential project title

**OpsFlow — Enterprise Workflow & Service Management Platform**

## Possible resume bullets after implementation

Use only the bullets whose evidence has been completed and verified:

- Built a full-stack workflow management platform using **Java, Spring Boot, React, TypeScript and PostgreSQL**, supporting service requests, role-based operations and approval workflows.
- Implemented **server-enforced RBAC, request lifecycle transitions, sequential approvals and audit logging**, with validation and persistence constraints to maintain data integrity.
- Developed **SLA monitoring and transactional outbox-based notifications**, using scheduled processing and idempotency to handle retries safely.
- Added automated backend, database and end-to-end tests with **JUnit, Testcontainers and Playwright**, and containerised the application with Docker and CI checks.

## Evidence required before claiming

| Resume phrase | Required evidence |
|---|---|
| Full-stack platform | Working React UI integrated with Spring Boot APIs and PostgreSQL |
| RBAC | Backend role and resource-level checks with allowed/denied tests |
| Approval workflows | Persisted workflow definitions/instances and tested sequential approvals |
| Audit logging | Persisted append-only audit events for required actions |
| SLA monitoring | Deadline calculation, scheduled escalation and integration tests |
| Transactional outbox | Outbox record created in same transaction and retry/deduplication tests |
| Automated tests | Actual test suite and recorded command output |
| Docker/CI | Working Docker setup and successful pipeline run |

Do not invent users, adoption, request volumes, latency, uptime, accuracy or performance improvements. Add numerical metrics only after measuring them and retaining the measurement method/result.

# 0001-Modular-Monolith

- **Status:** Accepted
- **Date:** 2026-11-27

## Context

OpsFlow is a single-team portfolio project intended to demonstrate full-stack and enterprise software engineering. It contains related capabilities: identity, requests, approvals, SLA, notifications, audit and reporting. Starting with distributed services would add infrastructure and operational complexity before there is evidence it is needed.

## Decision

Use one Spring Boot deployable application organised into business modules, one React frontend and one PostgreSQL database. Module boundaries are enforced through package structure and application-service interfaces. Use a transactional outbox for post-commit event delivery.

## Consequences

Positive:

- Easier local setup, debugging, testing and deployment.
- Transactional consistency across request, approval, audit and outbox writes.
- Clear domain boundaries still demonstrate maintainable design.

Negative:

- Modules share a deployment and runtime.
- Build and deployment may become larger as the product grows.
- Module boundaries require discipline to prevent direct repository coupling.

Revisit only if measured operational or organisational needs justify a service extraction.