# Phase 10 — Containerisation, CI/CD, and Deployment

## Summary

Completed Phase 10 containerisation, CI/CD, and deployment readiness: added multi-stage `backend/Dockerfile` (non-root `opsflow` JRE 21 user + `/actuator/health/liveness` healthcheck) and `frontend/Dockerfile` (Node 24 build -> Nginx 1.27 Alpine SPA + API reverse proxy + security headers), added `application-prod.yml`, added a `fullstack` profile to `docker-compose.yml`, extended `.github/workflows/ci.yml` with Docker image build verification, and wrote `docs/DEPLOYMENT_AND_RUNBOOK.md`.

## Starting repository state

- Branch: `main` (Phases 08–09 pushed at commit `a8eefe3`)
- Existing modules relevant to this phase: `docker-compose.yml`, `.github/workflows/ci.yml`, `README.md`

## Scope completed

- [x] Added `backend/Dockerfile` and `backend/.dockerignore`.
- [x] Added `backend/src/main/resources/application-prod.yml` (`cookie-secure: true`, `db/migration` only).
- [x] Added `frontend/Dockerfile`, `frontend/.dockerignore`, and `frontend/nginx.conf`.
- [x] Updated `docker-compose.yml` with `backend` and `frontend` services under `profiles: ["fullstack"]`.
- [x] Updated `.github/workflows/ci.yml` with `docker` build verification job.
- [x] Created `docs/DEPLOYMENT_AND_RUNBOOK.md` and updated `README.md`.
- [x] Verified `docker compose config`, `docker build ./backend`, and `docker build ./frontend`.

## Design decisions

- **Non-root JRE runtime:** `backend/Dockerfile` builds the Spring Boot fat JAR with `eclipse-temurin:21-jdk-alpine` and runs as non-root user `opsflow` on `eclipse-temurin:21-jre-alpine`.
- **Opt-in `fullstack` Compose profile:** Keeps `docker compose up -d postgres` fast for local IDE development while allowing `docker compose --profile fullstack up --build -d` to launch the full containerized stack.
- **Production profile isolation:** `application-prod.yml` restricts Flyway to `classpath:db/migration` so local synthetic demo seeds are never applied in production.

## Files/modules changed

- `backend/Dockerfile`, `backend/.dockerignore`
- `backend/src/main/resources/application-prod.yml`
- `frontend/Dockerfile`, `frontend/.dockerignore`, `frontend/nginx.conf`
- `docker-compose.yml`
- `.github/workflows/ci.yml`
- `docs/DEPLOYMENT_AND_RUNBOOK.md`, `README.md`
- `docs/phase-reports/phase-10-plan.md`, `docs/phase-reports/phase-10-report.md`

## Database migrations

None in Phase 10.

## API/UI changes

None in Phase 10; Nginx proxies `/api/` to `backend:8080` in the `fullstack` Compose profile.

## Tests and checks

| Command | Result | Notes |
|---|---|---|
| `docker compose config -q; docker compose --profile fullstack config -q` | Passed (exit 0) | Both default and `fullstack` Compose configs valid. |
| `docker build -t opsflow-backend:local ./backend` | Passed (exit 0) | Built multi-stage Java 21 Spring Boot image (`opsflow-backend:local`). |
| `docker build -t opsflow-frontend:local ./frontend` | Passed (exit 0) | Built multi-stage Node 24 + Nginx 1.27 image (`opsflow-frontend:local`). |

## Manual verification

- Verified `docker build` outputs for both `opsflow-backend:local` and `opsflow-frontend:local`.

## Security and data-integrity considerations

- Backend container runs as non-root `opsflow` user.
- `application-prod.yml` enforces `cookie-secure: true` and excludes local seed data.
- Nginx sets `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, and `Referrer-Policy: strict-origin-when-cross-origin`.

## Known limitations / deferred work

- External cloud hosting (Render/Vercel/Neon) is not provisioned from this local workspace; `docs/DEPLOYMENT_AND_RUNBOOK.md` documents the required environment variables and migration/rollback steps.
- Optional Phase 11 stretch features (attachments, CSV export, Redis caching) remain unimplemented by design until requested.

## Documentation updated

- Added `docs/DEPLOYMENT_AND_RUNBOOK.md`, `docs/phase-reports/phase-10-plan.md`, `docs/phase-reports/phase-10-report.md`, and updated `README.md`.

## Git status

Committed and pushed Phase 10 to `origin/main`.

## Next phase recommendation

All 10 core phases from `docs/IMPLEMENTATION_ROADMAP.md` are complete. Next steps are optional: run live Playwright E2E tests against `docker compose --profile fullstack up -d`, or review `docs/RESUME_EVIDENCE.md` against the verified implementation.
