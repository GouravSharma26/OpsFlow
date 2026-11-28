# Data Model and Lifecycle Rules

## 1. Data modelling principles

- PostgreSQL is the system of record.
- Use UUID primary keys and UTC timestamps (`timestamptz`).
- Use Flyway migrations as the sole schema-evolution mechanism.
- Prefer normalised relational tables for mutable business data. Use JSONB only for bounded, sanitised audit/change metadata or carefully justified flexible configuration.
- Add foreign keys, uniqueness and check constraints for important invariants.
- Use optimistic locking for service requests and other concurrently edited aggregates.

## 2. Core entities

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

## 3. Relationships overview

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

## 4. Request transition matrix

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

## 5. State invariants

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

## 6. Request key generation

Use a database-safe approach such as a sequence-backed number combined with year prefix, or a dedicated counter table locked transactionally. Do not generate keys using `count(*) + 1`, because concurrent submissions can collide. The key may be `OPS-YYYY-NNNNN`; handle rollover and uniqueness at the database layer.

## 7. Migrations and seeding

- Use Flyway `V1__...sql`, `V2__...sql`, etc.
- Migrations must be deterministic and safe for a fresh database.
- Do not edit an already-applied migration; create a new migration.
- Seed categories, SLA policies and synthetic demo identities using an explicit local/dev profile or repeatable seed script.
- Production must not start with publicly known credentials.
