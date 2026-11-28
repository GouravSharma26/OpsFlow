# Phase 02 Plan — Persistence and Common API Foundation

## Current state

- Phase 01 scaffold is complete: `docker-compose.yml` (PostgreSQL 16), `backend/` (Java 21, Spring Boot 3.4.5, Actuator probes), `frontend/` (React, TypeScript strict, Vite, Tailwind CSS), and `.github/workflows/ci.yml`.
- Docker daemon `29.9.2` is running locally.
- No Flyway migrations, JPA entities, repositories, global error handling, `Clock` bean, or request key generator exist yet.

## Objective

Establish a reliable PostgreSQL persistence layer managed solely by Flyway, core domain JPA entities and repositories separated from API DTOs, RFC 7807 Problem Details global error handling, UTC `Clock` abstraction, a concurrency-safe database request key generator, and local-only synthetic seed data.

## Scope

### In scope

- Add `spring-boot-starter-data-jpa`, `flyway-core`, `flyway-database-postgresql`, `postgresql`, and Testcontainers (`spring-boot-testcontainers`, `testcontainers-postgresql`, `junit-jupiter`) to `backend/pom.xml`.
- Configure `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`, and Flyway locations per profile (`application.yml`, `application-local.yml`, `application-test.yml`).
- Flyway `V1__init_core_schema.sql` creating `departments`, `users` (with circular `manager_user_id` FK added safely), `request_categories`, `request_key_counters`, `service_requests`, `request_comments`, `audit_events`, and `outbox_events` with UUID PKs, UTC `TIMESTAMPTZ`, check constraints, unique constraints, and indexes.
- Local-only repeatable seed `db/seed/local/R__seed_local_data.sql` (loaded only in `local` profile) for synthetic departments, categories, and demo users.
- `common/time/TimeConfig.java` providing UTC `Clock`.
- `common/ids/RequestKeyGenerator.java` + `PostgresRequestKeyGenerator.java` using atomic `INSERT ... ON CONFLICT DO UPDATE ... RETURNING` on `request_key_counters`.
- `common/api/GlobalExceptionHandler.java` + `CorrelationIdFilter.java` returning RFC 7807 `ProblemDetail` with `code`, `correlationId`, and `fieldErrors` without leaking internal details.
- Core JPA entities and Spring Data JPA repositories in `identity`, `organisation`, `requests`, `audit`, and `notifications` packages.
- Integration tests against real PostgreSQL (Testcontainers) verifying Flyway migration, unique/FK/check constraints, concurrent request key generation, and Problem Details error responses.

### Out of scope

- Authentication endpoints, JWT/session security, or Spring Security filter chain (Phase 03).
- Service request REST endpoints, transition state machine, and frontend pages (Phase 04).
- Approval workflow tables (`workflow_definitions`, `workflow_stages`, `request_approvals`) and SLA policies (`sla_policies`) (Phases 05–06).

## Design and implementation approach

- **Schema evolution:** Flyway is the sole schema-evolution mechanism (`ddl-auto: validate`).
- **Circular FK:** Create `departments` without `manager_user_id` FK, create `users` referencing `departments`, then `ALTER TABLE departments ADD CONSTRAINT fk_departments_manager ...`.
- **Request key generation:** Use `request_key_counters(year PK, last_value)` with atomic PostgreSQL `INSERT ... ON CONFLICT (year) DO UPDATE SET last_value = request_key_counters.last_value + 1 RETURNING last_value` formatted as `OPS-YYYY-NNNNN` using the injected UTC `Clock`.
- **Error handling:** Use Spring 6 `ProblemDetail` with stable `code` property, `correlationId`, and `fieldErrors` list for validation errors, plus 409 `REQUEST_VERSION_CONFLICT` for `OptimisticLockingFailureException`.

## Modules / files expected to change

- `backend/pom.xml`
- `backend/src/main/resources/application.yml`, `application-local.yml`
- `backend/src/main/resources/db/migration/V1__init_core_schema.sql`
- `backend/src/main/resources/db/seed/local/R__seed_local_data.sql`
- `backend/src/main/java/com/opsflow/common/time/TimeConfig.java`
- `backend/src/main/java/com/opsflow/common/ids/RequestKeyGenerator.java`, `PostgresRequestKeyGenerator.java`
- `backend/src/main/java/com/opsflow/common/api/CorrelationIdFilter.java`, `FieldValidationError.java`, `GlobalExceptionHandler.java`
- `backend/src/main/java/com/opsflow/organisation/domain/...`, `organisation/infrastructure/...`
- `backend/src/main/java/com/opsflow/identity/domain/...`, `identity/infrastructure/...`
- `backend/src/main/java/com/opsflow/requests/domain/...`, `requests/infrastructure/...`
- `backend/src/main/java/com/opsflow/audit/domain/...`, `audit/infrastructure/...`
- `backend/src/main/java/com/opsflow/notifications/domain/...`, `notifications/infrastructure/...`
- `backend/src/test/java/com/opsflow/...` (Testcontainers config, migration/constraint tests, key generator concurrency test, Problem Details test)
- `docs/phase-reports/phase-02-report.md`

## Data migrations and compatibility

- `V1__init_core_schema.sql` targets a fresh PostgreSQL 16 database.
- `R__seed_local_data.sql` uses `ON CONFLICT DO NOTHING` and is only enabled under `spring.profiles.active=local`.

## API and UI impact

- No new business REST endpoints in Phase 02; global `ProblemDetail` error handling applies to all future `/api/v1` endpoints.
- Frontend unchanged in Phase 02.

## Security / privacy impact

- Local seed data uses only synthetic `@opsflow.local` identities and is isolated to `local` profile.
- `GlobalExceptionHandler` redacts stack traces, SQL exceptions, and internal class names from responses.

## Test plan

- Start PostgreSQL via `docker compose up -d postgres` and verify container health.
- Run `.\mvnw.cmd -B test` with Testcontainers PostgreSQL covering:
  - Context load + Flyway migration + Actuator health probes.
  - Unique, FK, and check constraint enforcement on `users`, `departments`, `request_categories`, `service_requests`, `request_comments`, `outbox_events`.
  - `PostgresRequestKeyGenerator` sequential and concurrent uniqueness.
  - `GlobalExceptionHandler` validation error (`400`), malformed JSON (`400`), and unexpected error (`500` without stack trace) responses.

## Risks and mitigations

- **Testcontainers startup on Windows Docker:** Docker Desktop 29.9.2 is verified running; reuse a single `@ServiceConnection` PostgreSQL container across test classes to keep test execution fast.

## Acceptance criteria

- [ ] `V1__init_core_schema.sql` applies cleanly to empty PostgreSQL 16.
- [ ] `ddl-auto: validate` passes against the migrated schema.
- [ ] Unique, FK, and check constraints are verified by PostgreSQL integration tests.
- [ ] `PostgresRequestKeyGenerator` generates unique `OPS-YYYY-NNNNN` keys under concurrency.
- [ ] Validation and error responses use Problem Details format without leaking internals.
- [ ] `.\mvnw.cmd -B test` passes with 0 failures.

## Rollback / recovery considerations

Database is local/fresh; `docker compose down -v` resets the local PostgreSQL volume cleanly if needed.
