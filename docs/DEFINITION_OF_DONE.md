# Definition of Done

A feature or phase is complete only when the applicable checks below are met.

## Business behaviour

- Requirements and user roles are documented.
- Success, validation failure and permission-denied behaviour are defined.
- State transitions are explicit and enforced on the backend.
- No fake data is presented as live persisted data.

## Backend

- Controllers are thin and use validated DTOs.
- Business rules live in domain/application services.
- Transaction boundaries are explicit.
- Database constraints and migrations are present where applicable.
- Errors use the common Problem Details format.
- API contract/OpenAPI is updated.
- Object-level authorisation is tested.

## Frontend

- Responsive page and reusable components are implemented.
- Loading, empty, error and success states are present.
- Forms have labels, validation and clear feedback.
- Buttons and navigation perform real actions.
- Keyboard and focus behaviour are usable.
- Backend permissions are not assumed from frontend visibility.

## Testing

- Domain unit tests cover positive and negative paths.
- Persistence/API integration tests cover affected data and security behaviour.
- Frontend tests cover user interactions.
- E2E test updated for changed core journeys where applicable.
- All executed checks and skipped checks are reported accurately.

## Documentation and delivery

- README/setup docs are updated.
- Architecture, data model, API and security docs are updated if changed.
- Phase plan and report are present.
- `git diff` and `git status` reviewed.
- No secrets, generated build artefacts or unintended files are included.
- No commit/push/deploy was performed without explicit authorisation.

A feature is not done merely because the UI renders or the API compiles.
