# ADR 0001 — Use a Modular Monolith

- **Status:** Accepted
- **Date:** 2026-11-27

## Context

OpsFlow is a single-team portfolio project intended to demonstrate full-stack and enterprise software engineering. It contains related capabilities: identity, requests, approvals, SLA, notifications, audit and reporting. Starting with distributed services would add infrastructure and operational complexity before there is evidence it is needed.

## Decision

Use one Spring Boot deployable application organised into business modules, one React frontend and one PostgreSQL database. Module boundaries are enforced through package structure and application-service interfaces. Use a transactional outbox for post-commit event delivery.

## Consequences

Positive:

- Easier local setup, debugging, testing and deployment.
- Transactional consistency across request, approval, audit and outbox writes.
- Clear domain boundaries still demonstrate maintainable design.

Negative:

- Modules share a deployment and runtime.
- Build and deployment may become larger as the product grows.
- Module boundaries require discipline to prevent direct repository coupling.

Revisit only if measured operational or organisational needs justify a service extraction.
