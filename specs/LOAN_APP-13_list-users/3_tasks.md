# LOAN_APP-13: Tasks

How each task is done is in `docs/WAY_OF_WORKING.md` (ADDING NEW FUNCTIONALITY). For this ticket only, Javier approved
ahead of time every step that needs their approval.

## List the users
[x]1. Domain: the `ListUsers` IN port, the `FindUsers` OUT port with its placeholder, and `ListUsersService`.
[x]2. Repository: find all, newest first (same instant: by id). Remove the placeholder and its test. Finish the layer.
[x]3. Controller: `GET /v1/users` with its OpenAPI annotations. Finish the layer.
[IN PROGRESS]4. End to end: an operator lists the users (newest first, themselves included), nobody registered gives an empty list, and everyone else is refused. Then `./mvnw verify` and the gates pass.

## Docs and close
[]5. Update the docs: README (the endpoint), `specs/IMPORTANT_NOTES.md` (operators see every user in the list) and the roadmap (feature 2).
[]6. Last task: no `TODO` naming `LOAN_APP-13` is left, `./mvnw verify` passes, the SonarQube gate passes with no open issues, and the ticket state is set to FINISHED.
