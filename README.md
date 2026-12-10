# OpsFlow — Enterprise Workflow & Service Management Platform

OpsFlow is a portfolio-grade, full-stack enterprise workflow platform. It allows employees to raise service requests, managers to approve controlled actions, agents to resolve work, and administrators to monitor service performance and platform governance.

The project is designed to demonstrate practical software engineering: Java, Spring Boot, SQL, relational data modelling, REST APIs, role-based access control, workflow state management, auditability, background processing, automated testing, and deployment.

> **Implementation status:** This repository pack is a specification and build guide. It does not claim that the application has already been implemented. Resume claims must only be added after the corresponding features exist and pass verification.

## Primary goals

- Build a complete, usable enterprise application rather than a static dashboard or CRUD demo.
- Use a modular monolith with a clear domain structure; do not introduce microservices without a demonstrated need.
- Keep PostgreSQL as the source of truth.
- Make business rules explicit, testable, and enforced on the server.
- Provide a clean, responsive, accessible interface with realistic operational workflows.
- Maintain documentation, automated tests, migrations, and a repeatable local development environment.

## Technology baseline

| Area | Preferred technology |
|---|---|
| Backend | Java 21, Spring Boot 3.x, Spring Security, Spring Data JPA |
| API | REST, JSON, `/api/v1`, OpenAPI documentation |
| Database | PostgreSQL 16+; Flyway migrations |
| Frontend | React, TypeScript, Vite |
| Client data | TanStack Query; React Hook Form and schema validation |
| Styling | Tailwind CSS or a consistent component system; accessible HTML |
| Background work | Spring scheduling + transactional outbox; Redis may be added for cache/rate limits |
| Testing | JUnit 5, Mockito, Testcontainers, Vitest, React Testing Library, Playwright |
| Dev environment | Docker Compose, Git, GitHub Actions |

Pin compatible dependency versions in the generated manifests. Do not upgrade major versions casually during implementation.

## First read

1. `AGENTS.md` — mandatory engineering instructions for the coding agent.
2. `ANTIGRAVITY_START_HERE.md` — exact kickoff prompt and phase execution rules.
3. `docs/PRODUCT_REQUIREMENTS.md` — users, business flows, scope and acceptance criteria.
4. `docs/SYSTEM_ARCHITECTURE.md` — module boundaries and technical architecture.
5. `docs/DATA_MODEL.md` and `docs/API_CONTRACT.md` — persistence and API contracts.
6. `docs/IMPLEMENTATION_ROADMAP.md` — phase-by-phase build plan.

## Repository target structure

```text
opsflow/
├── AGENTS.md
├── README.md
├── docker-compose.yml
├── .env.example
├── backend/
│   ├── pom.xml
│   └── src/main/java/.../opsflow/
├── frontend/
│   ├── package.json
│   └── src/
├── docs/
│   ├── PRODUCT_REQUIREMENTS.md
│   ├── SYSTEM_ARCHITECTURE.md
│   ├── DATA_MODEL.md
│   ├── API_CONTRACT.md
│   ├── SECURITY_AND_GOVERNANCE.md
│   ├── UI_UX_SPEC.md
│   ├── TEST_STRATEGY.md
│   ├── IMPLEMENTATION_ROADMAP.md
│   ├── DEFINITION_OF_DONE.md
│   ├── RESUME_EVIDENCE.md
│   └── adr/
└── .github/workflows/
```

## Local development target

The repository supports both local dev servers and a full-stack Docker Compose profile:

```bash
# 1. Start PostgreSQL
docker compose up -d postgres

# 2. Backend (from backend/, local profile)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# 3. Frontend (from frontend/)
npm install
npm run dev

# Or run the full stack in Docker (PostgreSQL + Backend + Nginx Frontend on :8088):
docker compose --profile fullstack up --build -d
```

See [docs/DEPLOYMENT_AND_RUNBOOK.md](docs/DEPLOYMENT_AND_RUNBOOK.md) for production configuration, Flyway migration, and rollback procedures.

The agent must create the actual wrapper files, scripts and environment configuration as part of the relevant implementation phase. Never commit secrets. Use `.env.example` with safe placeholders.

## Product boundaries

OpsFlow is a simulated internal service-management platform for portfolio and learning purposes. It is not a real HRMS, ITSM product, payment system, or production incident-management service. Use synthetic users and data only.
