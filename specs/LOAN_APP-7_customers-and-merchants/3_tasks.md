# LOAN_APP-7: Tasks

How each task is done (`docs/WAY_OF_WORKING.md`, ADDING NEW FUNCTIONALITY):
* **Tests first.** Write the skeleton of the component and all the task's tests, run them to show they compile and fail,
  and wait for their approval before implementing. Approved tests are staged.
* **Then the implementation**, until all the tests pass and coverage is 100%. The changes are committed only when you say
  so.
* **Layers are finished** at the end of tasks 9, 11 and 16: the normal tests, JaCoCo at 100%, the SonarQube gate, detekt
  and Semgrep all pass. SonarQube is started with `./sonar up` if it is not running.
* **Until the repositories exist** (tasks 6 to 9), each OUT port has a placeholder implementation that throws
  `UnsupportedOperationException`, with a `// TODO(<date>, Javier) LOAN_APP-7: implemented in Repositories` comment and
  a test that expects the exception. Tasks 10 and 11 replace them and remove those tests.
* **Existing tests** change only with your permission. I ask before touching each group.
* Commits are `[LOAN_APP-7] ...` with `Change-Type: behavioral`, except task 1 (`structural`) and the docs-only ones.

## Subjects of the error messages (structural)
[x]1. Give every violation a `Subject` (`PAYMENT_PLAN`, `QUOTE`): `ValidationFailedException`, `FieldViolation`, the validators, the advice, and `ViolationMessages` with labels per subject and no default. No message or response changes. The list of changes to the existing tests is approved first; having no behavior to add, it has no failing run.

## Domain
[x]2. Add the subjects `USER` and `MERCHANT`, the rules `HAS_EMOJI`, `AT_LEAST` and `AT_MOST` (with their `FieldViolation.Code`) and their sentences.
[x]3. Add the four domain exceptions, their `ProblemCode` values and lines of `refusalForLog`; the advice answers them with a placeholder until tasks 13, 14 and 16.
[x]4. Add the models `User`, `UserValues`, `Merchant` and `MerchantValues`, with `UserValidator` and `MerchantValidator` (every rule at its limits, emojis, all problems at once).
[x]5.1. Add `UserAuthorization`: a user can only see their own data.
[x]5.2. Add `DefaultCreditLimit`, `UserProperties`, its configuration class and `app.users.default-credit-limit`.
[x]6. Register a user: the `RegisterUser` IN port, the `SaveUser` OUT port with its placeholder, and `RegisterUserService`.
[x]7. Get a user: the `GetUser` IN port, the `FindUser` OUT port with its placeholder, and `GetUserService`.
[x]8. Register a merchant: the `RegisterMerchant` IN port, the `SaveMerchant` OUT port with its placeholder, and `RegisterMerchantService`.
[x]9. Get a merchant: the `GetMerchant` IN port, the `FindMerchant` OUT port with its placeholder, and `GetMerchantService`. Finish the layer.

## Repository
[x]10. Add `V3__create_user_and_merchant.sql` and `repository/user`: insert only (never overwrite), duplicate id and duplicate email (other capitals, two threads), each CHECK, find, and no email in the logs on a duplicate. Remove the user placeholders.
[x]11. Add `repository/merchant`: save (two with the same name) and find. Remove the merchant placeholders. Finish the layer.

## Controller
[x]12. Merged into tasks 13, 14 and 16: each error is answered with the endpoint that produces it, and tested through it with the service mocked to throw.
[x]13. `POST /v1/users`: request (`id` in the body), validator (all missing fields at once, decimal age), adapter, response, `Location`, the answers for "already registered" and "email taken", OpenAPI annotations. No header needed.
[x]14. `GET /v1/users/{userId}`, with the answer for "user not found" and its OpenAPI annotations.
[x]15. `POST /v1/merchants`, with its OpenAPI annotations.
[x]16. `GET /v1/merchants/{merchantId}`, with the answer for "merchant not found" (the last of the placeholder) and its OpenAPI annotations. Finish the layer.

## End to end and docs
[x]17. End-to-end tests (package `e2e`), one per use case with its main error, the emails that differ only in capitals and two simultaneous registrations. Written and approved, then run with `./mvnw verify`.
[x]18. Update the docs: README (the new endpoints, who can call them, that only the login application may reach `POST /v1/users`, the credit limit property), the roadmap (feature 2), and a new `specs/IMPORTANT_NOTES.md` with the business decisions (users, customers, operators, registration, merchants), read first according to `AGENTS.md`. `docs/ARCHITECTURE.md` is not touched: it holds technical rules only.
[x]19. Last task: no `TODO` naming `LOAN_APP-7` is left, `./mvnw verify` passes, the SonarQube gate passes with no open issues, and the ticket state is set to FINISHED.
