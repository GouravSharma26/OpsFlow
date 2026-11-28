# Phase 00 — Repository Assessment

## 1. Repository and branch state

- **Workspace path:** `c:\Gourav Sharma\work\OpsFlow`
- **Git state:** Not initialized as a Git repository locally (`git status`, `git branch -a`, and `git log` all returned `fatal: not a git repository (or any of the parent directories): .git`).
- **Remote repository:** `https://github.com/GouravSharma26/OpsFlow.git` (verified via `git ls-remote`: accessible and currently empty with no branches or commits).
- **Root configuration files present:** `.gitignore` and `.env.example` exist at the repository root.
- **Installed local tooling (verified):**
  - **Java:** OpenJDK `21.0.12.1` LTS (Eclipse Adoptium)
  - **Maven:** Apache Maven `3.9.9`
  - **Node.js:** `v24.13.0`
  - **npm:** `11.6.2`
  - **Docker:** `29.9.2`
  - **Git:** `2.46.0.windows.1`

## 2. Existing framework and dependency versions

No application manifests or source code exist yet (`backend/pom.xml`, `frontend/package.json`, `docker-compose.yml`, and `.github/workflows/` are all absent).

Per `README.md` and `AGENTS.md`, the target technology baseline is:

| Area | Target baseline |
|---|---|
| Backend | Java 21, Spring Boot 3.x, Spring Security, Spring Data JPA, Flyway |
| Database | PostgreSQL 16+ |
| Frontend | React, TypeScript (strict mode), Vite, TanStack Query, React Hook Form |
| Testing | JUnit 5, Mockito, Testcontainers, Vitest, React Testing Library, Playwright |
| CI / Local Env | Docker Compose, GitHub Actions |

## 3. What exists vs. what is missing

### What exists

- **Engineering & process rules:** `AGENTS.md`, `ANTIGRAVITY_START_HERE.md`, `README.md`
- **Environment & Git templates:** `.env.example`, `.gitignore`
- **Blueprint files:** `OpsFlow_Project_Blueprint.md`, `OpsFlow_Project_Blueprint.docx`
- **Specification documents (`docs/`):**
  - `docs/PRODUCT_REQUIREMENTS.md`
  - `docs/SYSTEM_ARCHITECTURE.md`
  - `docs/DATA_MODEL.md`
  - `docs/API_CONTRACT.md`
  - `docs/SECURITY_AND_GOVERNANCE.md`
  - `docs/UI_UX_SPEC.md`
  - `docs/TEST_STRATEGY.md`
  - `docs/IMPLEMENTATION_ROADMAP.md`
  - `docs/DEFINITION_OF_DONE.md`
  - `docs/RESUME_EVIDENCE.md`
- **ADRs & phase templates:** `docs/adr/0001-modular-monolith.md`, `docs/phase-reports/PHASE_PLAN_TEMPLATE.md`, `docs/phase-reports/PHASE_REPORT_TEMPLATE.md`

### What is missing

- Git repository initialization (`.git`).
- `docker-compose.yml` for local PostgreSQL 16+.
- `backend/` Spring Boot 3.x project, Maven wrapper (`mvnw` / `mvnw.cmd`), `pom.xml`, profiles, and `/actuator/health` liveness/readiness configuration.
- `frontend/` React + TypeScript + Vite project, strict TS config, API base config, and initial app shell.
- `.github/workflows/` CI pipeline for backend and frontend checks.
- All Phase 02–10 domain modules, Flyway migrations, security/auth, tests, and operational docs.

## 4. Risks, contradictions, and decisions needing user input

1. **No Git repository initialized yet:**
   - `AGENTS.md` and `ANTIGRAVITY_START_HERE.md` require checking `git status` and `git diff` before reporting, and Phase 01 targets CI on a branch/PR.
   - **Decision needed:** Confirm whether we should run `git init` (without committing unless you authorize commits) at the start of Phase 01.
2. **Spring Boot 3.x & Frontend styling baseline:**
   - `README.md` specifies `Spring Boot 3.x` and `Tailwind CSS or a consistent component system`.
   - **Proposal:** Pin a current stable Spring Boot 3.4.x (or 3.5.x) release and use Tailwind CSS + TypeScript strict mode in `frontend/`. Please confirm if you prefer a different Spring Boot 3.x minor version or styling library.
3. **Optional Redis in Phase 01:**
   - `IMPLEMENTATION_ROADMAP.md` notes: *"optional Redis service only if a first-phase use case is approved."*
   - **Proposal:** Omit Redis in Phase 01 since no Phase 01 feature requires caching or distributed rate limiting yet.
4. **Upcoming Phase 03 & Phase 06 decisions (flagging early, no action needed in Phase 01):**
   - **Auth mechanism (Phase 03):** Short-lived in-memory access token + `HttpOnly`/`Secure`/`SameSite` refresh cookie with rotation & CSRF, vs. session-based Spring Security. Will require an ADR before Phase 03.
   - **SLA start point (Phase 06):** `PRODUCT_REQUIREMENTS.md` notes submission vs. approval completion; `IMPLEMENTATION_ROADMAP.md` recommends submission. Will confirm before Phase 06.

## 5. Proposed Phase 01 Plan (Scaffold and developer foundation)

*Do not implement until approved by the user.*

### Objective
Create a reproducible monorepo and runnable application skeleton for the backend, frontend, local PostgreSQL database, and CI checks, without pulling in Phase 02+ domain/persistence features.

### In scope
1. **Local database (`docker-compose.yml`):**
   - PostgreSQL 16 service configured via `.env.example` variables (`POSTGRES_DB=opsflow`, `POSTGRES_USER=opsflow_app`, port `5432`) with a healthcheck.
2. **Backend scaffold (`backend/`):**
   - Maven project with Java 21, Spring Boot 3.x, and Maven wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/`).
   - Minimal dependencies for Phase 01: `spring-boot-starter-web`, `spring-boot-starter-actuator`, `spring-boot-starter-validation`, `spring-boot-starter-test`.
   - `com.opsflow.OpsFlowApplication` and base package structure (`common/config`, `common/api`).
   - `application.yml` and `application-local.yml` configuring `SERVER_PORT`, CORS for `FRONTEND_ORIGIN`, and Actuator liveness/readiness probes (`/actuator/health/liveness`, `/actuator/health/readiness`) with `show-details: never` (no secrets exposed).
   - Basic Spring Boot context load and health endpoint test (`MockMvc` / `@SpringBootTest`).
3. **Frontend scaffold (`frontend/`):**
   - React + TypeScript (`strict: true`) + Vite application.
   - `package.json` with scripts for `dev`, `build`, `typecheck` (`tsc --noEmit`), `lint`, and `test` (Vitest).
   - Typed `lib/config.ts` reading `VITE_API_BASE_URL` and minimal `App.tsx` shell with accessible layout.
   - Basic smoke test verifying the app shell renders.
4. **CI workflow (`.github/workflows/ci.yml`):**
   - Backend job: Java 21 setup + `./mvnw test` in `backend/`.
   - Frontend job: Node 24 (or 22 LTS) setup + `npm ci`, `npm run typecheck`, `npm run lint`, `npm run test`, `npm run build` in `frontend/`.
5. **Documentation & phase artifacts:**
   - `docs/phase-reports/phase-01-plan.md` before editing.
   - Update `README.md` if any local startup commands need adjustment.
   - `docs/phase-reports/phase-01-report.md` after verification.

### Out of scope
- Flyway migrations, JPA entities, authentication, or business endpoints (Phase 02+).
- Redis container.

### Verification plan
- `docker compose up -d postgres` and verify PostgreSQL healthcheck passes.
- `cd backend && ./mvnw test` and start backend locally to verify `/actuator/health/liveness` and `/actuator/health/readiness` return `200 UP` without sensitive details.
- `cd frontend && npm install && npm run typecheck && npm run test && npm run build`.
