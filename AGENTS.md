# AGENTS.md — OpsFlow Engineering Rules

These instructions apply to every coding agent and every phase of this repository.

## 1. Mission

Build OpsFlow as a reliable, maintainable, portfolio-grade enterprise workflow application. Prioritise working business logic, data integrity, security, testability and clear engineering over visual gimmicks or unnecessary complexity.

## 2. Mandatory workflow before editing

1. Inspect the existing repository, current branch, Git status, project manifests and all relevant documentation.
2. Do not overwrite existing work or initialise a second application inside an existing one.
3. Compare the current codebase with `docs/IMPLEMENTATION_ROADMAP.md` and identify the exact phase and scope requested.
4. Before a phase, create or update `docs/phase-reports/phase-XX-plan.md` with: current state, objective, in-scope files/modules, design decisions, test plan, risks and acceptance criteria.
5. Implement only the approved phase. Do not silently pull future-phase features into the current phase.
6. Run the relevant automated checks and report exact commands and results. Never claim a check passed if it was not run.
7. Update README and technical docs when implementation changes contracts, setup, schema, security or behaviour.
8. Create `docs/phase-reports/phase-XX-report.md` with implemented changes, files changed, test results, known limitations and next phase recommendation.
9. Do not commit, push, deploy, delete data, rotate secrets or run destructive migrations unless explicitly requested by the user.

## 3. Code quality

- Use Java 21 and a compatible Spring Boot 3.x release unless the existing repository establishes a different compatible baseline.
- Use a modular monolith. Keep domain modules separate; do not create microservices for this project.
- Use constructor injection, clear interfaces, small classes, meaningful names and cohesive packages.
- Keep controllers thin. Put business rules in application/domain services, persistence behind repositories, and DTOs separate from entities.
- Never expose JPA entities directly from REST endpoints.
- Validate input on the server. Use DTO validation and explicit domain invariants.
- Use database constraints as a second line of defence for critical invariants.
- Use transactions for multi-row business operations. Explain transaction boundaries.
- Use optimistic locking for concurrently edited requests.
- Avoid generic `Utils`, god classes, hidden global state, duplicated business rules and premature abstraction.
- Prefer explicit code over clever reflection or excessive framework magic.
- Keep dependency count low and justify any new library.

## 4. Database and data integrity

- Use PostgreSQL as the source of truth.
- All schema changes must be versioned with Flyway migrations. Do not rely on Hibernate `ddl-auto=update` outside throwaway local experiments; use schema validation.
- Use UUID primary keys, UTC instants for timestamps, foreign keys, unique constraints, check constraints and indexes where justified.
- Use `NUMERIC` for exact decimal values if money is ever added; do not use floating-point for money.
- Use pagination and bounded result sizes for collection endpoints.
- Use parameterised queries. Never concatenate user input into SQL.
- Audit records are append-only through application behaviour. Do not provide a normal API to edit or delete audit history.
- Never seed real personal data. Seed clearly synthetic demo users and requests only.

## 5. API rules

- Prefix APIs with `/api/v1`.
- Use request/response DTOs and consistent validation.
- Use RFC 7807-style Problem Details for errors, with a stable machine-readable error code where useful.
- Return appropriate HTTP status codes; do not return HTTP 200 for failures.
- Support pagination, filtering and sorting through explicit allow-listed parameters.
- Document endpoints in OpenAPI and keep `docs/API_CONTRACT.md` in sync.
- Do not leak stack traces, SQL details, secrets or internal exception messages to clients.

## 6. Security rules

- Enforce authorisation on the backend for every protected resource and operation. Frontend route guards are UX only, not security controls.
- Use least-privilege role permissions and object-level access checks.
- Hash passwords with a strong adaptive password encoder supported by Spring Security.
- Never store access tokens in browser localStorage or sessionStorage.
- If using refresh cookies, make them HttpOnly, Secure in production, SameSite appropriately configured, rotated on use and protected against CSRF.
- Restrict CORS to configured frontend origins.
- Validate uploaded file type, size and content if attachments are implemented. Do not allow arbitrary executable uploads.
- Redact credentials, tokens and sensitive request content from logs.
- Keep secrets in environment variables or managed secret stores. `.env` must be ignored by Git.
- Include safe error handling, login throttling and security tests before calling the app production-ready.

## 7. Workflow and audit rules

- A request's status can change only through a named, validated domain transition.
- Never accept arbitrary status values from a client and persist them directly.
- Each important state transition must be authorised, transactional, recorded in audit history and produce a domain event/outbox record where notifications are required.
- Approval decisions must be bound to the active approval step and authorised approver.
- A request must not be resolved while mandatory approvals remain pending.
- Prevent duplicate approval actions and duplicate event delivery from causing duplicate business effects.
- Store the workflow version used by a request so later template changes do not rewrite its history.

## 8. Frontend rules

- Use TypeScript strict mode. Avoid `any`; explain unavoidable boundary types.
- Build reusable components around actual design-system needs, not speculative abstraction.
- Every major page must include loading, empty, error and success states.
- Forms need inline validation, accessible labels and clear submit feedback.
- Tables need useful filters, pagination, sorting indicators and responsive behaviour.
- Use semantic HTML, keyboard navigation, visible focus states and accessible colour contrast.
- Avoid excessive gradients, glassmorphism, animated counters, fake charts, emoji icons and decorative clutter.
- Do not fabricate analytics. Every displayed metric must be calculated from persisted data or explicitly labelled sample data.

## 9. Testing rules

- Add unit tests for domain rules and services.
- Add integration tests for repository queries, transaction boundaries, security rules and API endpoints.
- Use a real PostgreSQL test container for database integration tests where practical; H2 is not a substitute for PostgreSQL-specific behaviour.
- Add frontend tests for forms, route permissions and core interactions.
- Add end-to-end tests for the main requester → approval → agent → resolution journey.
- Test both allowed and denied role/resource combinations.
- Add regression tests for every fixed defect.
- Do not lower coverage thresholds or delete tests merely to make CI green.

## 10. Git and delivery

- Use small, descriptive branches and commits when the user authorises commits.
- Do not make broad formatting-only changes mixed with business logic.
- Keep `.env`, build outputs, IDE files and local databases out of Git.
- Before reporting completion, inspect `git diff`, `git status`, changed files and test output.
- Report incomplete items honestly. Distinguish implemented, tested, manually verified and planned behaviour.

## 11. Scope control

The target is a polished modular monolith, not a clone of a commercial ITSM suite. Do not add Kubernetes, service mesh, microservices, Kafka, AI agents, complex BPMN, multi-tenancy or a plugin marketplace unless a later user-approved requirement justifies it. A small number of thoroughly implemented features is better than many non-functional modules.

## 12. Source of truth and conflicts

Use this priority order:

1. Explicit latest user instruction.
2. `AGENTS.md`.
3. `docs/PRODUCT_REQUIREMENTS.md` and `docs/DEFINITION_OF_DONE.md`.
4. `docs/IMPLEMENTATION_ROADMAP.md`.
5. Other architecture/API/data documents.

If documents conflict or a requirement is ambiguous, identify the conflict in the phase plan and choose the least risky, smallest implementation consistent with the product goals. Do not silently invent a business rule.
