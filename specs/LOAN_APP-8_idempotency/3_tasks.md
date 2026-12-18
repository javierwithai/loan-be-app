# LOAN_APP-8: Tasks

How each task is done (`docs/WAY_OF_WORKING.md`, ADDING NEW FUNCTIONALITY):
* **Tests first.** Write the skeleton of the component and all the task's tests, run them to show they compile and fail,
  and wait for their approval before implementing. Approved tests are staged.
* **Then the implementation**, until all the tests pass and coverage is 100%. The changes are committed only when you say
  so.
* **Layers are finished** at the end of tasks 6, 7 and 9: the normal tests, JaCoCo at 100%, the SonarQube gate, detekt
  and Semgrep all pass. SonarQube is started with `./sonar up` if it is not running.
* **Until the repository exists** (task 7), each OUT port has a placeholder implementation that throws
  `UnsupportedOperationException`, with a `// TODO(<date>, Javier) LOAN_APP-8: implemented in Repositories` comment and a
  test that expects the exception. Task 7 replaces them and removes those tests.
* **The mechanism comes first and works on its own.** It is applied to the registration of a merchant only in the last
  tasks (8 and 9).
* **Existing tests** change only with your permission. I ask before touching each group. Tasks 1, 8 and 9 change some.
* Commits are `[LOAN_APP-8] ...` with `Change-Type: behavioral`, except task 1 (`structural`) and the docs-only ones.

## Validators (structural)
[x]1. Let `MerchantValidator` give its problems as a list (`violations`), so that a service can join the problems of two validators: `validate` keeps throwing as it does now, built on the new method. The other validators are not touched: no ticket needs them yet. No behavior changes, and no existing test changes: the tests of `violations` are new.

## Domain
[x]2. Add `OperationAlreadyPerformedException`, its `ProblemCode` value (409) and line of `refusalForLog`; the advice answers it with a placeholder until task 9.
[x]3. Add `IdempotencyKeyValidator` (blank, 64 and 65 characters; the length is counted in characters, as the database counts it, so 64 emojis are accepted), the sentences of the field `Idempotency-Key` (the same for every subject) and the advice naming the property `idempotencyKey` as that header. 
[x]4. Removed: the keys no longer expire, so there is no lifetime to configure. The number stays, so the others do not change.
[x]5. Check a key: the `CheckOperationNotPerformed` IN port, the `FindIdempotencyKey` OUT port with its placeholder, and `CheckOperationNotPerformedService` (found, not found).
[x]6. Mark a key: the `MarkOperationPerformed` IN port, the `SaveIdempotencyKey` OUT port with its placeholder, and `MarkOperationPerformedService` (it needs a transaction already running). Finish the layer.

## Repository
[x]7. Add `V4__create_idempotency_key.sql` and `repository/idempotencykey`: find (not found, found), save (a new key, a duplicate, two threads with the same key, capitals, accents and a trailing space count, 64 characters and 64 emojis fit, 65 are refused by the table). Remove the placeholders. Finish the layer.

## Merchants
[x]8. `IdempotencyComponent`, a facade over the validator and the check and mark services (the operations depend on it alone), and `RegisterMerchantService` with a key, and its wiring: the key in `RegisterMerchant.Input`, the order of the checks (permission, all problems together, key used, save, mark, log), the adapter and the required header `Idempotency-Key` of the controller, which passes it on (a missing one is a 400). Changes the existing tests of the service and of the controller, with permission (given).
[x]9. `POST /v1/merchants` answers "already performed" with a 409 (the last of the placeholder, whose test is removed) and documents the header and the 409 in OpenAPI. Finish the layer.

## End to end and docs
[x]10. End-to-end tests (package `e2e`): a retry, a different request with the same key, a refused request that keeps no key, and two simultaneous requests. Written and approved, then run with `./mvnw verify`. It changes the existing end-to-end tests of merchants, which have to send a key, with permission.
[IN PROGRESS]11. Update the docs: the README (the header and the answer), `specs/IMPORTANT_NOTES.md` (what a key is and that callers should make them random), and `docs/ARCHITECTURE.md` (the technical rule: an operation checks its key after validating, and marks it in its own transaction).
[]12. Last task: no `TODO` naming `LOAN_APP-8` is left, `./mvnw verify` passes, the SonarQube gate passes with no open issues, and the ticket state is set to FINISHED.
