# Antigravity Start Here — OpsFlow

## What to do first

Do not start coding immediately. First inspect the repository and read:

- `AGENTS.md`
- `README.md`
- `docs/PRODUCT_REQUIREMENTS.md`
- `docs/SYSTEM_ARCHITECTURE.md`
- `docs/DATA_MODEL.md`
- `docs/API_CONTRACT.md`
- `docs/SECURITY_AND_GOVERNANCE.md`
- `docs/IMPLEMENTATION_ROADMAP.md`
- `docs/DEFINITION_OF_DONE.md`

Then produce `docs/phase-reports/phase-00-repository-assessment.md` containing:

1. Repository and branch state.
2. Existing framework and dependency versions, if any.
3. What exists and what is missing relative to this specification.
4. Risks, contradictions or decisions that need user input.
5. A proposed Phase 1 plan. Do not implement Phase 1 until the user approves the plan.

## Initial Antigravity prompt

Copy the following prompt into Antigravity after placing this pack at the repository root:

```text
You are the senior full-stack engineer responsible for building OpsFlow.

Read AGENTS.md and every document listed in ANTIGRAVITY_START_HERE.md before making changes. Treat the documentation as the product contract. Inspect the repository thoroughly; preserve existing work and do not assume this is an empty repository.

Your first task is documentation and repository assessment only. Create docs/phase-reports/phase-00-repository-assessment.md with the existing state, gaps, risks, and a proposed Phase 1 implementation plan. Do not write application code, install dependencies, change manifests, make commits, deploy, or run destructive commands in this first task.

The long-term goal is a secure, polished, testable modular-monolith workflow management platform using Java 21, Spring Boot 3.x, PostgreSQL, React, and TypeScript. Follow the scope boundaries in AGENTS.md. Do not build microservices or add unapproved features.

After the assessment, stop and present the report and proposed Phase 1 plan for review.
```

## Phase execution prompt template

Use one prompt per phase. Replace `N` and the phase title with the roadmap values.

```text
Implement only Phase N: [PHASE TITLE] from docs/IMPLEMENTATION_ROADMAP.md.

Before coding:
1. Re-read AGENTS.md and the relevant product, architecture, data, API and security docs.
2. Inspect current code and Git status.
3. Create docs/phase-reports/phase-NN-plan.md with scope, design, files/modules, risks and specific tests.
4. Do not proceed if the phase would violate an existing contract; explain the conflict first.

During implementation:
- Follow the plan and keep changes cohesive.
- Add/update migrations, tests, API docs and UI states as applicable.
- Do not introduce features from future phases.
- Do not use fake data to make a feature appear complete.
- Do not commit, push, deploy or run destructive actions unless explicitly authorised.

Before reporting:
- Run relevant backend/frontend tests, formatting and build checks.
- Inspect git diff and git status.
- Create docs/phase-reports/phase-NN-report.md with files changed, implemented behaviour, commands and exact results, limitations and next steps.
- Update README and design docs if implementation changed them.

Report what is implemented, what is tested, what is only manually checked, and what remains incomplete. Never invent passing test counts or performance numbers.
```

## Suggested phase order

1. Repository assessment and project scaffold.
2. Backend foundation, database migrations, health endpoints and error handling.
3. Authentication, roles, departments and object-level authorisation.
4. Service request lifecycle, comments and assignment.
5. Approval workflow and immutable workflow snapshots.
6. SLA calculation, scheduled escalation, outbox and notifications.
7. Audit trail and operational analytics.
8. React application, role-aware navigation and core pages.
9. Frontend-backend integration and full user journeys.
10. Security hardening, test expansion, Docker, CI and deployment.

The roadmap document contains the detailed acceptance criteria for each phase. The phases can be split into smaller sub-phases if the repository state or available time requires it.
