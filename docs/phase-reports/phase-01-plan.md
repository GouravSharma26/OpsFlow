# Phase 01 Plan — Scaffold and Developer Foundation

## Current state

- Local workspace at `c:\Gourav Sharma\work\OpsFlow` contains specification docs (`docs/`), `.env.example`, `.gitignore`, `AGENTS.md`, `ANTIGRAVITY_START_HERE.md`, and `README.md`.
- Remote GitHub repository `https://github.com/GouravSharma26/OpsFlow.git` is accessible and empty.
- No `backend/`, `frontend/`, `docker-compose.yml`, or `.github/workflows/` exist yet.

## Objective

Create a reproducible monorepo and runnable application skeleton for the backend (Java 21, Spring Boot 3.4.5), frontend (React, TypeScript strict mode, Vite, Tailwind CSS), local PostgreSQL 16 database (Docker Compose), and GitHub Actions CI, without pulling in Phase 02+ persistence or business features.

## Scope

### In scope

- Initialize local Git repository (`main` branch) and configure `origin` remote (`https://github.com/GouravSharma26/OpsFlow.git`) without committing or pushing.
- `docker-compose.yml` for PostgreSQL 16 using `.env.example` defaults (`opsflow`, `opsflow_app`, port `5432`) and a `pg_isready` healthcheck.
- `backend/` Spring Boot 3.4.5 Maven project (Java 21) with Maven wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/`), `OpsFlowApplication`, CORS configuration (`FRONTEND_ORIGIN`), `application.yml` / `application-local.yml`, and safe `/actuator/health/liveness` + `/actuator/health/readiness` endpoints (`show-details: never`).
- Backend unit/integration smoke tests (`OpsFlowApplicationTests` verifying context load and liveness/readiness health endpoints).
- `frontend/` React 19 + TypeScript (`strict: true`) + Vite + Tailwind CSS application with `lib/config.ts` (`VITE_API_BASE_URL`), accessible `App.tsx` shell, ESLint, and Vitest + React Testing Library smoke test.
- `.github/workflows/ci.yml` running backend tests and frontend typecheck, lint, test, and build.
- Update `README.md` if needed and create `docs/phase-reports/phase-01-report.md`.

### Out of scope

- Flyway migrations, JPA entities, PostgreSQL datasource wiring in Spring Boot (Phase 02).
- Authentication, users, roles, or security filters (Phase 03).
- Redis container (not needed in Phase 01).
- Committing or pushing to GitHub.

## Design and implementation approach

- Keep `backend/` and `frontend/` cleanly separated at the repo root per `README.md`.
- Pin explicit versions in `backend/pom.xml` (`spring-boot-starter-parent` 3.4.5, Java 21) and `frontend/package.json`.
- Configure Spring Boot Actuator liveness and readiness probes explicitly (`management.endpoint.health.probes.enabled=true`, `management.endpoint.health.show-details=never`) so no sensitive environment or configuration data is exposed.
- Configure CORS via `app.cors.allowed-origins` defaulting to `http://localhost:5173` (overridable via `FRONTEND_ORIGIN`).

## Modules / files expected to change

- `docker-compose.yml`
- `backend/pom.xml`, `backend/mvnw`, `backend/mvnw.cmd`, `backend/.mvn/wrapper/maven-wrapper.properties`
- `backend/src/main/java/com/opsflow/OpsFlowApplication.java`
- `backend/src/main/java/com/opsflow/common/config/WebConfig.java`
- `backend/src/main/resources/application.yml`, `backend/src/main/resources/application-local.yml`
- `backend/src/test/java/com/opsflow/OpsFlowApplicationTests.java`
- `frontend/package.json`, `frontend/tsconfig.json`, `frontend/tsconfig.app.json`, `frontend/tsconfig.node.json`, `frontend/vite.config.ts`, `frontend/index.html`, `frontend/eslint.config.js`
- `frontend/src/main.tsx`, `frontend/src/App.tsx`, `frontend/src/App.test.tsx`, `frontend/src/index.css`, `frontend/src/lib/config.ts`, `frontend/src/test/setup.ts`
- `.github/workflows/ci.yml`
- `docs/phase-reports/phase-01-report.md`

## Data migrations and compatibility

None in Phase 01. PostgreSQL container is provisioned for Phase 02 readiness.

## API and UI impact

- Exposes `GET /actuator/health/liveness` and `GET /actuator/health/readiness` returning `{"status":"UP"}` without details.
- Frontend renders a minimal accessible OpsFlow shell reading `VITE_API_BASE_URL`.

## Security / privacy impact

- No secrets committed; `.env.example` remains placeholder-only.
- Actuator `show-details: never` prevents leaking environment/config details.
- CORS restricted to configured `FRONTEND_ORIGIN`.

## Test plan

- `docker compose up -d postgres` and verify `postgres` container healthcheck is `healthy`.
- `cd backend && ./mvnw test` (context load + MockMvc health endpoint tests).
- `cd frontend && npm install && npm run typecheck && npm run lint && npm run test && npm run build`.

## Risks and mitigations

- **Maven wrapper download / network issues:** Generate wrapper using installed Maven 3.9.9 (`mvn wrapper:wrapper`) so `mvnw` / `mvnw.cmd` are standard and reproducible.
- **Port conflicts on 5432, 8080, or 5173:** Configurable via `.env` / environment variables.

## Acceptance criteria

- [ ] `docker compose up -d postgres` starts PostgreSQL 16 and passes healthcheck.
- [ ] `backend` compiles and passes `./mvnw test`, and `/actuator/health/liveness` + `/actuator/health/readiness` return `200 UP` without exposing secrets.
- [ ] `frontend` passes `typecheck`, `lint`, `test`, and `build`.
- [ ] `.github/workflows/ci.yml` is present and valid for backend and frontend jobs.
- [ ] `docs/phase-reports/phase-01-report.md` is written with exact commands and results.

## Rollback / recovery considerations

All changes are new scaffold files in an uncommitted working tree; reverting is trivial via removing the new directories/files.
