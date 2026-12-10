# Phase 10 Plan — Containerisation, CI/CD, and Deployment

## Current state

- Phases 00–09 are complete and pushed to `origin/main` (`a8eefe3`), with 30 backend tests passing against PostgreSQL 16 and 4 frontend tests + typecheck + lint (0 warnings) + build passing.
- `docker-compose.yml` currently provisions only `postgres:16-alpine`; there are no backend/frontend Dockerfiles, `application-prod.yml`, or deployment runbook.

## Objective

Containerize the Spring Boot backend and React frontend with non-root/hardened runtime images, add a `fullstack` Docker Compose profile, add `application-prod.yml`, extend `.github/workflows/ci.yml` to verify Docker builds, and document deployment, migration, and rollback procedures.

## Scope

### In scope

- `backend/Dockerfile` (multi-stage Temurin 21 JDK -> JRE, non-root `opsflow` user, liveness healthcheck) + `backend/.dockerignore`.
- `backend/src/main/resources/application-prod.yml` (production-safe profile: `cookie-secure: true`, no local seed migrations, required env vars).
- `frontend/Dockerfile` (multi-stage Node 24 build -> Nginx 1.27 Alpine SPA) + `frontend/nginx.conf` + `frontend/.dockerignore`.
- `docker-compose.yml` updated with `backend` and `frontend` services under `profiles: ["fullstack"]` while preserving `docker compose up -d postgres`.
- `.github/workflows/ci.yml` updated with a `docker` job building both images.
- `docs/DEPLOYMENT_AND_RUNBOOK.md` and `README.md` updates.
- Verify `docker build` for both images, `docker compose config`, backend test suite, and frontend checks.

### Out of scope

- Provisioning external cloud hosting accounts or Kubernetes manifests (explicitly out of scope per `AGENTS.md`).

## Acceptance criteria

- [ ] `backend/Dockerfile` and `frontend/Dockerfile` build cleanly.
- [ ] `docker-compose.yml` validates cleanly for both default (`postgres`) and `fullstack` profiles.
- [ ] Production profile never loads local demo seed data and enforces secure cookies.
- [ ] Deployment and rollback runbook is documented in `docs/DEPLOYMENT_AND_RUNBOOK.md`.
- [ ] All backend and frontend checks pass.
