# Phase 02 — Persistence and Common API Foundation

## Summary

Implemented the Phase 02 PostgreSQL persistence foundation, Flyway schema and local-only seed migrations, core JPA entities and repositories separated from API DTOs, UTC `Clock` abstraction, concurrency-safe `OPS-YYYY-NNNNN` request key generator, and RFC 7807 Problem Details global exception handling with `X-Correlation-Id` tracking.

## Starting repository state

- Branch: `main`
- Git status: Phase 01 scaffold files untracked (no commits made)
- Existing modules relevant to this phase: `backend/pom.xml`, `common/config/WebConfig.java`, `application.yml`, `application-local.yml`

## Scope completed

- [x] Added `spring-boot-starter-data-jpa`, `flyway-core`, `flyway-database-postgresql`, `postgresql`, and Testcontainers (`1.21.4`) to `backend/pom.xml`.
- [x] Configured `spring.jpa.hibernate.ddl-auto: validate`, `open-in-view: false`, UTC JDBC timezone, and profile-specific Flyway locations.
- [x] Added `V1__init_core_schema.sql` creating `departments`, `users` (with circular `fk_departments_manager`), `request_categories`, `request_key_counters`, `service_requests`, `request_comments`, `audit_events`, and `outbox_events` with UUID PKs, UTC `TIMESTAMPTZ`, check constraints, unique constraints, and indexes.
- [x] Added local-only repeatable seed `db/seed/local/R__seed_local_data.sql` for synthetic departments, categories, and `@opsflow.local` demo users.
- [x] Implemented `TimeConfig` (UTC `Clock`), `RequestKeyGenerator` / `PostgresRequestKeyGenerator`, `CorrelationIdFilter`, `FieldValidationError`, and `GlobalExceptionHandler`.
- [x] Implemented core JPA entities and repositories in `organisation`, `identity`, `requests`, `audit`, and `notifications`.
- [x] Verified against real PostgreSQL 16 (`postgres:16-alpine`) via Testcontainers and started local `opsflow-postgres` container via Docker Compose.

## Design decisions

- **Testcontainers `1.21.4`:** Overrode `testcontainers.version` in `backend/pom.xml` to `1.21.4` (from Spring Boot 3.4.5's `1.20.x` BOM default) for compatibility with Docker Engine `29.9.2`.
- **Concurrency-safe request key generation:** Used `request_key_counters(year, last_value)` with atomic PostgreSQL `INSERT ... ON CONFLICT (year) DO UPDATE SET last_value = request_key_counters.last_value + 1 RETURNING last_value` formatted with the injected UTC `Clock`.
- **Problem Details format:** Standardized on Spring `ProblemDetail` with `code`, `correlationId`, and `fieldErrors`, mapping `OptimisticLockingFailureException` to `409 REQUEST_VERSION_CONFLICT` and redacting internal details on `500 INTERNAL_ERROR`.

## Files/modules changed

- `backend/pom.xml`
- `backend/src/main/resources/application.yml`, `application-local.yml`
- `backend/src/main/resources/db/migration/V1__init_core_schema.sql`
- `backend/src/main/resources/db/seed/local/R__seed_local_data.sql`
- `backend/src/main/java/com/opsflow/common/time/TimeConfig.java`
- `backend/src/main/java/com/opsflow/common/ids/RequestKeyGenerator.java`, `PostgresRequestKeyGenerator.java`
- `backend/src/main/java/com/opsflow/common/api/CorrelationIdFilter.java`, `FieldValidationError.java`, `GlobalExceptionHandler.java`
- `backend/src/main/java/com/opsflow/organisation/domain/Department.java`, `RequestCategory.java`
- `backend/src/main/java/com/opsflow/organisation/infrastructure/DepartmentRepository.java`, `RequestCategoryRepository.java`
- `backend/src/main/java/com/opsflow/identity/domain/UserRole.java`, `User.java`
- `backend/src/main/java/com/opsflow/identity/infrastructure/UserRepository.java`
- `backend/src/main/java/com/opsflow/requests/domain/RequestPriority.java`, `RequestStatus.java`, `CommentVisibility.java`, `ServiceRequest.java`, `RequestComment.java`
- `backend/src/main/java/com/opsflow/requests/infrastructure/ServiceRequestRepository.java`, `RequestCommentRepository.java`
- `backend/src/main/java/com/opsflow/audit/domain/AuditEvent.java`
- `backend/src/main/java/com/opsflow/audit/infrastructure/AuditEventRepository.java`
- `backend/src/main/java/com/opsflow/notifications/domain/OutboxStatus.java`, `OutboxEvent.java`
- `backend/src/main/java/com/opsflow/notifications/infrastructure/OutboxEventRepository.java`
- `backend/src/test/java/com/opsflow/support/PostgresIntegrationTestBase.java`
- `backend/src/test/java/com/opsflow/OpsFlowApplicationTests.java`
- `backend/src/test/java/com/opsflow/persistence/SchemaConstraintsIntegrationTest.java`
- `backend/src/test/java/com/opsflow/common/ids/PostgresRequestKeyGeneratorIntegrationTest.java`
- `backend/src/test/java/com/opsflow/common/api/GlobalExceptionHandlerTest.java`
- `docs/phase-reports/phase-02-plan.md`, `docs/phase-reports/phase-02-report.md`

## Database migrations

- `V1__init_core_schema.sql`: Applied and validated by Flyway + Hibernate `ddl-auto: validate` against PostgreSQL 16.
- `db/seed/local/R__seed_local_data.sql`: Included under `local` profile only.

## API/UI changes

- Added global `ProblemDetail` exception handling and `X-Correlation-Id` response header for `/api/v1/**`.
- No frontend changes in Phase 02.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `docker compose up -d postgres` | Passed (exit 0) | `opsflow-postgres` (`postgres:16-alpine`) running and `healthy` on port `5432`. |
| `$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'; Set-Location backend; .\mvnw.cmd -B test` | Passed (exit 0) | 12 tests run, 0 failures, 0 errors, 0 skipped across `OpsFlowApplicationTests` (3), `GlobalExceptionHandlerTest` (4), `PostgresRequestKeyGeneratorIntegrationTest` (1), and `SchemaConstraintsIntegrationTest` (4). |

## Manual verification

- Verified `docker compose ps` reports `opsflow-postgres` as `Up ... (healthy)`.
- Verified Testcontainers PostgreSQL 16 logs show Flyway migration `V1` applied cleanly and Hibernate `ddl-auto: validate` succeeded.

## Security and data-integrity considerations

- `ddl-auto: validate` prevents unintended schema drift.
- Unique, FK, lowercase-email, status/priority, and `RESOLVED`/`CLOSED` check constraints are enforced at the database layer.
- `GlobalExceptionHandler` does not expose stack traces, SQL exceptions, or internal class names.

## Known limitations / deferred work

- On Windows with Docker Desktop `desktop-linux` context, Testcontainers required `DOCKER_HOST=npipe:////./pipe/dockerDesktopLinuxEngine` in the shell environment.
- `R__seed_local_data.sql` uses a placeholder BCrypt hash; real password hashing and `/auth/*` endpoints will be wired in Phase 03.
- Approval (`workflow_definitions`, `workflow_stages`, `request_approvals`) and SLA (`sla_policies`) tables are deferred to Phases 05–06.

## Documentation updated

- Added `docs/phase-reports/phase-02-plan.md` and `docs/phase-reports/phase-02-report.md`.

## Git status

All Phase 01 and Phase 02 files are in the local working tree on `main` (no commits made, per `AGENTS.md`).

## Next phase recommendation

Proceed to **Phase 03 — Authentication and access control** (create auth ADR, implement Spring Security + password hashing, `/auth/login`, `/auth/refresh`, `/auth/logout`, `/auth/me`, object-level access checks, frontend sign-in/auth bootstrap, and security tests).
