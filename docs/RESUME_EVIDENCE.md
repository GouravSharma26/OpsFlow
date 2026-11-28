# Resume Evidence — Do Not Use Before Verification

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
