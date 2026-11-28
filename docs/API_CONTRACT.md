# API Contract — Initial REST Surface

This document defines the initial API shape. The exact DTO fields may be refined during implementation, but the resource boundaries, authorisation rules and lifecycle semantics must remain consistent. Keep OpenAPI and this document synchronised.

## 1. Conventions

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

## 2. Authentication

| Method | Path | Purpose | Access |
|---|---|---|---|
| POST | `/auth/login` | Authenticate user | Public, rate-limited |
| POST | `/auth/refresh` | Rotate refresh credential | Refresh credential + CSRF protection |
| POST | `/auth/logout` | Revoke refresh credential/session | Authenticated |
| GET | `/auth/me` | Current user and effective permissions | Authenticated |

Use only one selected auth design; document it in an ADR. Suggested design: short-lived access token held in frontend memory, refresh token in a Secure/HttpOnly/SameSite cookie, rotation and revocation server-side, CSRF token protection on refresh/logout. Never place tokens in localStorage.

## 3. Users and organisation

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

## 4. Service requests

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

## 5. Approvals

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

## 6. SLA and queues

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/work-queue/mine` | Current agent's assigned queue | AGENT/MANAGER/ADMIN |
| GET | `/work-queue/department` | Department queue | MANAGER/ADMIN; scoped |
| GET | `/sla/overdue` | Overdue requests | MANAGER/ADMIN; scoped |
| GET | `/sla/policies` | List policies | ADMIN |
| POST | `/sla/policies` | Create policy | ADMIN |
| PATCH | `/sla/policies/{id}` | Update/deactivate policy | ADMIN |

## 7. Notifications and audit

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/notifications` | Current user's notifications | Authenticated; own records only |
| POST | `/notifications/{id}/read` | Mark own notification read | Recipient only |
| POST | `/notifications/read-all` | Mark own notifications read | Authenticated |
| GET | `/audit` | Search audit history | ADMIN; scoped manager view if approved |
| GET | `/audit/{id}` | Audit detail | ADMIN or authorised auditor |

Do not allow editing or deleting audit events through standard APIs.

## 8. Dashboard endpoints

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/dashboard/requester` | My request summary | REQUESTER and other authenticated users for own summary |
| GET | `/dashboard/agent` | Assigned queue metrics | AGENT/MANAGER/ADMIN |
| GET | `/dashboard/manager` | Department approval/SLA metrics | MANAGER/ADMIN; scoped |
| GET | `/dashboard/admin` | Organisation-level metrics | ADMIN |

Metrics must include the time window and denominator where relevant. For example, SLA compliance should disclose whether it is calculated over resolved requests in a period or all requests due in a period. Keep calculation definitions in `docs/PRODUCT_REQUIREMENTS.md` or a reporting note.

## 9. Health endpoints

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/actuator/health/liveness` | Process liveness | Public or platform-only |
| GET | `/actuator/health/readiness` | Dependency readiness | Public or platform-only |

Do not disclose sensitive environment/configuration information from actuator endpoints.

## 10. Filtering and response shape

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

## 11. API acceptance checks

- Unauthenticated requests to protected endpoints return 401.
- Authenticated users without permission receive 403, or 404 when hiding resource existence is the chosen policy.
- Resource IDs cannot be used to read or modify another user's restricted request.
- Invalid state transitions fail without partial writes.
- Stale `expectedVersion` fails with a conflict and does not overwrite another update.
- Request validation errors identify invalid fields without exposing internals.
- Pagination size cannot exceed the configured maximum.
- Internal comments are never returned to requesters.
