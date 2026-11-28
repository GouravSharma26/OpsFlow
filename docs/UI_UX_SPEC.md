# UI/UX Specification

## 1. Visual direction

Build a calm, credible enterprise operations console. It should look like a product used by an internal service team, not a generic AI-generated admin template.

Design direction:

- Light neutral canvas with a restrained navy/blue primary colour and semantic status colours.
- Strong typography hierarchy, consistent spacing and compact but readable tables.
- Minimal shadows and borders; avoid unnecessary gradients, glassmorphism and large rounded cards everywhere.
- Use consistent icons from one library; do not use emoji as interface icons.
- Use real operational data and meaningful sample seed data.
- Desktop-first for operations tables, but responsive on tablet/mobile.

## 2. Application shell

- Left sidebar navigation with role-aware items.
- Top bar with page title/breadcrumb, global search only if functional, notifications and user menu.
- Main content region with consistent max-width and spacing.
- Optional contextual panel for request details and timeline.
- Clear active navigation state.

Navigation by role:

| Role | Main navigation |
|---|---|
| REQUESTER | My Dashboard, My Requests, New Request, Notifications |
| AGENT | Work Queue, Assigned to Me, Requests, Notifications |
| MANAGER | Team Queue, Pending Approvals, SLA Overview, Reports |
| ADMIN | Overview, Requests, Users, Departments, Categories, Workflows, SLA Policies, Audit Log |

A user's navigation is derived from server-returned permissions/role. Hiding links does not replace API security.

## 3. Required screens

### Authentication

- Sign-in form with email and password.
- Validation and generic authentication error messaging.
- Loading and disabled-submit states.
- No public self-registration unless explicitly added to the product scope.

### Role dashboard

- 3–5 meaningful summary metrics.
- One relevant queue or recent-activity section.
- One chart only when it communicates a useful trend or breakdown.
- Clear time window and empty state.
- All values from the API; no hard-coded dashboard metrics.

### Request list

- Table with request key, title, category, priority, status, requester, assignee and last-updated time as allowed by role.
- Filters for status, priority, category, date and assignment.
- Search by request key/title.
- Pagination with bounded page size.
- Row action menu only for operations the user is authorised to perform.
- Loading skeleton, empty result, error and retry states.

### Create request

- Title, description, category and priority.
- Inline validation and field-level errors.
- Clear save draft/submit actions if drafts are supported.
- Confirmation after submission including request key.

### Request detail

- Summary header with key, status, priority and category.
- Request description and requester information within permission scope.
- Assignment information and SLA due time.
- Timeline of status/approval events.
- Comments with clear distinction between requester-visible comments and internal work notes.
- Context-specific action panel (approve, assign, start work, request information, resolve, close, reopen).
- Confirmations for reject, cancel, close and reopen operations.

### Approval queue

- Requests awaiting the current user's decision only.
- Show requester, title, category, priority, submitted time and approval context.
- Approve and reject actions with optional comment/reason.
- Block duplicate decision submissions and show stale-state conflicts clearly.

### Agent work queue

- Assigned and department queues within permitted scope.
- Filters for priority, status and SLA ageing.
- Quick access to detail and allowed work transitions.

### Administration

- User and department management.
- Category configuration.
- Later phase: workflow templates and SLA policy configuration.
- Audit log with filters and detail view.
- Confirmation for deactivation and configuration changes.

## 4. Components and interaction patterns

- Reusable `StatusBadge`, `PriorityBadge`, `DataTable`, `EmptyState`, `ErrorState`, `ConfirmDialog`, `FormField`, `PageHeader`, `Timeline` and `MetricCard` components.
- Status colours must be consistent and labelled with text; never rely on colour alone.
- Forms preserve user-entered data after recoverable errors.
- Mutations show progress and prevent accidental duplicate clicks.
- Use toast/snackbar for brief confirmation only; keep important errors visible near the form or action.
- Use accessible dialogs with focus management and Escape behaviour.

## 5. Accessibility and responsiveness

- Semantic landmarks, headings and buttons.
- Keyboard navigation for menus, tabs, dialogs and tables.
- Visible focus indicators.
- Form labels and associated error messages.
- Adequate contrast and minimum comfortable touch targets.
- Responsive table strategy: horizontal scroll or prioritised columns; do not hide critical actions with no alternative.

## 6. UX anti-patterns to avoid

- Fake KPI values or charts.
- Every section rendered as a card.
- Oversized headings that waste viewport space.
- Excessive animation or gradient backgrounds.
- Decorative buttons with no working action.
- Dead navigation items.
- Placeholder text presented as implemented features.
- Frontend-only permission enforcement.
- Long unfiltered tables without pagination.
