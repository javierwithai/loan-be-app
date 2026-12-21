# LOAN_APP-14: Tasks

How each task is done: as in `specs/LOAN_APP-7_customers-and-merchants/3_tasks.md` (tests first and approved, then the
implementation, layers finished with the normal tests, JaCoCo at 100%, SonarQube, detekt and Semgrep). Commits are
`[LOAN_APP-14] ...` with `Change-Type: behavioral`. Existing tests change only with permission; I ask before touching
each group.

## Domain
[IN PROGRESS]1. Make the user id optional in `RegisterUser`, `SaveUser` and `RegisterUserService`: the id goes through as it came.

## Repository
[]2. `V6__user_id_auto_increment.sql` and the user entity: a null id is generated (first one 501, always above the highest), a given id is saved as it is, and a duplicate still becomes its exception. Finish the layer.

## Controller
[]3. `RegisterUserRequest.id` is optional; the response and `Location` carry the id assigned. Finish the layer.

## End-to-end
[]4. End-to-end tests of examples 1 to 4 of `1_spec.md`, the concurrent one included.

## Docs
[]5. Update `specs/IMPORTANT_NOTES.md`, `docs/ARCHITECTURE.md` and the README (see "Docs to change" in `2_design.md`), and check that no TODO naming this ticket is left.
