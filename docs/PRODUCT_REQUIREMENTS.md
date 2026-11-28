# Product Requirements Document (PRD)

## 1. Product overview

**Product name:** OpsFlow  
**Product type:** Internal enterprise workflow and service request management platform  
**Primary objective:** Demonstrate end-to-end software engineering by building a reliable system for submitting, approving, assigning, tracking and analysing internal service requests.

OpsFlow models a common enterprise process: an employee raises a request; the request may require manager approval; an authorised agent fulfils it; the requester confirms or receives resolution; and administrators review service performance and audit history.

The system is a portfolio-grade simulation using synthetic data. It must not be represented as a deployed commercial HRMS or ITSM system.

## 2. Problem statement

In many organisations, internal service requests arrive through disconnected email, chat and spreadsheets. This creates unclear ownership, inconsistent approvals, missed deadlines, weak traceability and limited operational reporting.

OpsFlow centralises the lifecycle and makes its key rules explicit: who can submit a request, who may approve it, who owns the work, which transitions are legal, when an SLA is breached, and how every important action is recorded.

## 3. Goals and success measures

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

## 4. Users and roles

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

## 5. Core domain concepts

- **Service request:** The main work item submitted by a requester.
- **Category:** A classification such as IT Access, Equipment, Facilities, Finance Operations or General Support. These are seed examples, not fixed production taxonomies.
- **Priority:** LOW, MEDIUM, HIGH or CRITICAL.
- **Status:** A server-controlled lifecycle state.
- **Assignment:** The current agent/owner responsible for fulfilment.
- **Approval instance:** A request-specific snapshot of the approval stages required at submission.
- **SLA policy:** A rule that determines the target response/resolution time for a priority or category.
- **Audit event:** An append-only record of a security- or business-significant action.
- **Outbox event:** A durable event record used to trigger downstream work after a database transaction commits.

## 6. Request lifecycle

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

## 7. Functional requirements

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

## 8. Non-functional requirements

- **Security:** backend-enforced RBAC and resource ownership, secure password hashing, input validation, safe errors and secrets management.
- **Reliability:** transactional updates, database constraints, idempotent background work and health endpoints.
- **Maintainability:** modular packages, DTOs, service-layer rules, migration scripts and architecture documentation.
- **Performance:** paginated reads, useful indexes, bounded queries and no N+1 behaviour on high-use list pages.
- **Accessibility:** semantic components, keyboard operation, visible focus and readable contrast.
- **Usability:** responsive layout, clear status labels, useful empty/loading/error states and confirmation for destructive actions.
- **Observability:** structured logs, correlation/request IDs, readiness/liveness endpoints and safe diagnostic information.

## 9. Out of scope for the first release

- Real employee payroll, tax or HRMS records.
- External customer-facing ticket portals.
- Multi-tenant SaaS billing and tenant isolation.
- Microservices, Kubernetes, service mesh or Kafka-based distributed architecture.
- BPMN designer or arbitrary user-authored code execution.
- AI-generated decisions or autonomous approval. GenAI may be added only as a clearly optional assistant that never bypasses deterministic validation or approval rules.
- Complex business-hours calendars and international holiday rules.
- Real sensitive personal data.

## 10. Demo seed data

Create synthetic demo accounts for each role and clearly document their credentials in local-only developer documentation or startup logs that are disabled in production. Prefer deterministic seed records and a reset script. Do not use real people, email addresses or personal data. Production seeds must never contain known default passwords.

## 11. Product acceptance scenario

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
