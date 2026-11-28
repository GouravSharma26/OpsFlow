# Phase 01 — Scaffold and Developer Foundation

## Summary

Created the Phase 01 monorepo scaffold for OpsFlow: local Git initialization (`main` branch, `origin` pointing to `https://github.com/GouravSharma26/OpsFlow.git`), PostgreSQL 16 `docker-compose.yml`, Java 21 / Spring Boot 3.4.5 backend with Maven wrapper and safe Actuator liveness/readiness probes, React 19 / TypeScript (strict) / Vite / Tailwind CSS v4 frontend shell, and GitHub Actions CI workflow.

## Starting repository state

- Branch: Uninitialized (no `.git` directory)
- Git status: Not a Git repository prior to Phase 01
- Existing modules relevant to this phase: Specification docs (`docs/`), `.env.example`, `.gitignore`, `README.md`

## Scope completed

- [x] Initialized local Git repository (`main`) and added `origin` remote (`https://github.com/GouravSharma26/OpsFlow.git`) without committing or pushing.
- [x] Added `docker-compose.yml` with PostgreSQL 16 (`opsflow`, `opsflow_app`, port `5432`) and `pg_isready` healthcheck.
- [x] Scaffolded `backend/` (Spring Boot `3.4.5`, Java `21`, Maven wrapper `3.3.4` / Maven `3.9.9`, `OpsFlowApplication`, `WebConfig` CORS, `application.yml` & `application-local.yml`, `/actuator/health/liveness` & `/actuator/health/readiness` with `show-details: never`, and `OpsFlowApplicationTests`).
- [x] Scaffolded `frontend/` (React `19`, TypeScript `5.7.2` strict mode, Vite `6`, Tailwind CSS `4`, ESLint `9`, Vitest `3`, `lib/config.ts`, `App.tsx`, and `App.test.tsx`).
- [x] Added `.github/workflows/ci.yml` for backend and frontend CI checks.

## Design decisions

- **Spring Boot 3.4.5 + Java 21:** Pinned in `backend/pom.xml` with minimal Phase 01 starters (`web`, `actuator`, `validation`, `test`).
- **Actuator probes:** Enabled `liveness` and `readiness` probes with `management.endpoint.health.show-details: never` so no sensitive environment/configuration details are exposed.
- **CORS:** Configured in `com.opsflow.common.config.WebConfig` for `/api/v1/**` using `app.cors.allowed-origins` (`FRONTEND_ORIGIN`, defaulting to `http://localhost:5173`).
- **Frontend styling & tooling:** Used Tailwind CSS v4 (`@tailwindcss/vite`) and `tsc -b --noEmit` for strict project-reference typechecking.
- **Redis:** Omitted in Phase 01 per roadmap guidance (no Phase 01 use case).

## Files/modules changed

- `docker-compose.yml`
- `backend/pom.xml`, `backend/mvnw`, `backend/mvnw.cmd`, `backend/.mvn/wrapper/maven-wrapper.properties`
- `backend/src/main/java/com/opsflow/OpsFlowApplication.java`
- `backend/src/main/java/com/opsflow/common/config/WebConfig.java`
- `backend/src/main/resources/application.yml`, `backend/src/main/resources/application-local.yml`
- `backend/src/test/java/com/opsflow/OpsFlowApplicationTests.java`
- `frontend/package.json`, `frontend/package-lock.json`, `frontend/tsconfig.json`, `frontend/tsconfig.app.json`, `frontend/tsconfig.node.json`, `frontend/vite.config.ts`, `frontend/eslint.config.js`, `frontend/index.html`
- `frontend/src/main.tsx`, `frontend/src/App.tsx`, `frontend/src/App.test.tsx`, `frontend/src/index.css`, `frontend/src/lib/config.ts`, `frontend/src/test/setup.ts`
- `.github/workflows/ci.yml`
- `docs/phase-reports/phase-01-plan.md`, `docs/phase-reports/phase-01-report.md`

## Database migrations

None in Phase 01 (scheduled for Phase 02).

## API/UI changes

- Backend exposes `GET /actuator/health/liveness` and `GET /actuator/health/readiness` returning `{"status":"UP"}` without component details.
- Frontend renders an accessible OpsFlow Phase 01 scaffold shell displaying the configured `VITE_API_BASE_URL`.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `Set-Location backend; .\mvnw.cmd -B test` | Passed (exit 0) | 3 tests in `OpsFlowApplicationTests` (`contextLoads`, `livenessEndpointReturnsUpWithoutDetails`, `readinessEndpointReturnsUpWithoutDetails`): 3 run, 0 failures, 0 errors, 0 skipped. |
| `Set-Location frontend; npm run typecheck` | Passed (exit 0) | `tsc -b --noEmit` with `strict: true`. |
| `Set-Location frontend; npm run lint` | Passed (exit 0) | `eslint .` with 0 errors/warnings. |
| `Set-Location frontend; npm run test` | Passed (exit 0) | Vitest: 1 test file, 1 test passed (`App.test.tsx`). |
| `Set-Location frontend; npm run build` | Passed (exit 0) | `tsc -b && vite build` produced `dist/`. |
| `docker compose config -q` | Passed (exit 0) | Validated `docker-compose.yml` syntax. |
| `docker compose up -d postgres` | Failed (exit 1) | Docker Desktop daemon not running on host (`//./pipe/dockerDesktopLinuxEngine` unavailable). |

## Manual verification

- Verified `git remote -v` points to `https://github.com/GouravSharma26/OpsFlow.git` on branch `main`.
- Verified `backend/target` and `frontend/node_modules`, `frontend/dist` are ignored by `.gitignore`.

## Security and data-integrity considerations

- No secrets or credentials committed; `.env.example` contains placeholders only.
- Actuator health details are disabled (`show-details: never`).
- CORS is restricted to configured `FRONTEND_ORIGIN`.

## Known limitations / deferred work

- `docker compose up -d postgres` could not start the container because the Docker Desktop daemon is not currently running on this machine. Start Docker Desktop before running `docker compose up -d postgres`.
- GitHub Actions CI workflow (`.github/workflows/ci.yml`) has not been executed on GitHub yet because no commit/push has been authorized.
- PostgreSQL datasource, Flyway migrations, JPA entities, and Problem Details error handling are deferred to Phase 02.

## Documentation updated

- Added `docs/phase-reports/phase-01-plan.md` and `docs/phase-reports/phase-01-report.md`.

## Git status

Initialized on `main` with all Phase 00/01 files untracked (no commits made, per `AGENTS.md`).

## Next phase recommendation

Proceed to **Phase 02 — Persistence and common API foundation** (Flyway migrations, core JPA entities/repositories, Problem Details global error handling, UTC `Clock` abstraction, concurrency-safe request key generator, and local synthetic seed data) once Docker Desktop is running and Phase 02 is approved.
