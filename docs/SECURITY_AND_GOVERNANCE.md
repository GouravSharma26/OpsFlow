# Security, Privacy and Governance Requirements

## 1. Security objectives

OpsFlow must demonstrate secure-by-default engineering for an internal enterprise application. Security is enforced at the backend and database boundaries; hiding a button in the frontend is not authorisation.

## 2. Authentication

Choose and document one authentication mechanism before implementation. Recommended portfolio approach:

- Short-lived access token (around 10–15 minutes) held in frontend memory only.
- Refresh token stored in a Secure, HttpOnly, SameSite cookie in production.
- Refresh-token rotation and server-side revocation, with only a cryptographic hash stored in the database.
- CSRF protection for cookie-authenticated refresh/logout endpoints.
- Logout revokes the current refresh token/session and clears the cookie.
- Passwords are stored using a strong adaptive one-way password hash supported by Spring Security.

If session-based Spring Security is selected instead, use Secure/HttpOnly/SameSite cookies and CSRF protection. Do not combine competing approaches casually. Record the decision in an ADR.

## 3. Authorisation model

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

## 4. Input and application security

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

## 5. Secrets and configuration

- Provide `.env.example` with placeholders only.
- Ignore `.env`, private keys, local database files, tokens and credentials.
- Keep separate local/test/production configuration profiles.
- Use managed secret storage for deployment.
- Never hard-code real provider API keys or default production passwords.
- Sanitize logs and error records; do not log passwords, auth headers, refresh tokens or full sensitive request bodies.

## 6. Audit governance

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

## 7. Privacy and synthetic data

- Use fictional names and reserved/example email domains in seeded data.
- Do not copy real employee records, contact details or company information into the demo.
- Collect only fields necessary for the workflows.
- Document the purpose of fields and avoid unnecessary sensitive attributes.
- Make demo credentials local-only and force password changes or disable demo users in production profiles.

## 8. Operational readiness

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
