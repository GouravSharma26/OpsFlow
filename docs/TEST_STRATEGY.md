# Test Strategy

## 1. Quality objective

Tests must verify business rules, authorisation, persistence behaviour and complete user journeys. A green build with only shallow controller tests is not sufficient.

## 2. Backend test layers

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

## 3. Frontend tests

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

## 4. End-to-end tests

Use Playwright or equivalent for at least these journeys:

1. Requester submits a request requiring approval.
2. Manager approves; request moves to the next legal state.
3. Agent accepts/starts work and resolves with a summary.
4. Requester views resolution and closes/reopens according to policy.
5. Unauthorized user attempts to open another request and is denied.
6. An approver attempts to decide a step assigned to another user and is denied.
7. A duplicate approval or stale update is rejected safely.
8. An overdue request is escalated once, even when the scheduler runs repeatedly.

## 5. Test data

- Use deterministic synthetic records.
- Build fixtures through builders/factories rather than duplicating large raw JSON objects.
- Keep tests independent and clean up state.
- Never depend on production services or real provider credentials.
- Provide a controlled demo seed profile separate from test fixtures.

## 6. CI checks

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

## 7. Completion reporting

For each phase, report exact test commands and outcomes. Separate:

- Automated tests executed and passed.
- Tests not run and why.
- Manual checks performed.
- Known gaps.

Do not fabricate test counts, coverage percentages, load numbers or security claims. If a test was skipped, say so.
