# LOAN_APP-2: Tasks

How each task is done (`docs/WAY_OF_WORKING.md`, ADDING NEW FUNCTIONALITY):
* **Tests first.** Write the skeleton of the component (signatures whose bodies throw `UnsupportedOperationException`)
  and all the task's tests, from the spec and the design. Run them to show they compile and fail. They are reviewed,
  adjusted and approved, and then staged (`git add`).
* **Then the implementation**, until all the tests pass and coverage is 100%. The changes are neither staged nor
  committed, so you can check that no test changed. They are committed only when you say so.
* **Layers are finished** at the end of tasks 8, 12 and 17: the normal tests, JaCoCo at 100%, the SonarQube gate, detekt
  and Semgrep all pass (`./mvnw test jacoco:report sonar:sonar`, then `./mvnw verify -DskipUTs`'s static analysis).
  SonarQube is started with `./sonar up` if it is not running.
* **Until the repository exists** (tasks 5 to 8), each OUT port has a placeholder implementation in
  `repository/paymentplan/PaymentPlanRepository`, so the application still starts: its methods throw
  `UnsupportedOperationException`, carry a `// TODO(<date>, Javier) LOAN_APP-2: implemented in Repositories` comment
  and have a test that expects the exception. Repositories (tasks 10 to 12) replaces them and removes those tests.
* Commits are `[LOAN_APP-2] ...` with `Change-Type: behavioral`, except the docs-only one.

## Domain
[x]1. Add `PlanFrequency`, `PlanStatus` and the `PaymentPlan` model with `retire()` and `accepts(amount)`, and `PaymentPlanAlreadyRetiredException`.
[x]2. Add the other domain exceptions: `ValidationFailedException` (never empty), `ForbiddenException`, `PaymentPlanNotFoundException`, `PaymentPlanCodeAlreadyExistsException`.
[x]3. Add `PaymentPlanValidator` and `PaymentPlanFilterValidator`, with every rule and message of the design.
[x]4. Add `OperatorAuthorization`, `AuthorizationProperties` and `AuthorizationConfiguration`, and `app.authorization.operator-ids` (operator 1 in the local profile, a comment in prod).
[x]5. Create a plan: the `CreatePaymentPlan` IN port, the `SavePaymentPlan` OUT port with its placeholder, and `CreatePaymentPlanService`.
[x]6. Get a plan: the `GetPaymentPlan` IN port, the `FindPaymentPlan` OUT port with its placeholder, and `GetPaymentPlanService`.
[x]7. List plans: the `ListPaymentPlans` IN port, the `FindPaymentPlans` OUT port with its placeholder, and `ListPaymentPlansService` (active or both statuses, amount filter).
[x]8. Retire a plan: the `RetirePaymentPlan` IN port, the `MarkPaymentPlanRetired` OUT port with its placeholder, and `RetirePaymentPlanService`, including the case where the conditional update answers `false`. Finish the layer.

## Repository
[]9. Add the migration `V2__create_payment_plan.sql` with its constraints, `PaymentPlanEntity`, `PaymentPlanJpaRepository`, `PaymentPlanEntityAdapter` and the Hibernate UTC property. The tests check the round trip, that the unique code and each CHECK reject what they should (inserted directly), and the order by `code`.
[]10. Implement `SavePaymentPlan` (duplicate code becomes `PaymentPlanCodeAlreadyExistsException`, also with two threads) and `FindPaymentPlan`; remove their placeholders and tests.
[]11. Implement `FindPaymentPlans` (by statuses: empty table, one plan, several, both statuses, ordered by `code`); remove its placeholder and test.
[]12. Implement `MarkPaymentPlanRetired` (an active plan, a retired one, an unknown id); remove the last placeholder and test. Finish the layer.

## Controller
[]13. Add the `ProblemCode` values `FORBIDDEN`, `PLAN_NOT_FOUND`, `PLAN_CODE_ALREADY_EXISTS` and `PLAN_ALREADY_RETIRED`, and the advice handlers for the domain exceptions (including the `ValidationFailedException` body). New test classes only: the existing advice tests do not change.
[]14. `POST /v1/payment-plans`: `CreatePaymentPlanRequest`, its validator, `PaymentPlanResponse`, `PaymentPlanAdapter`, the relative `Location`, the OpenAPI annotations, and the numbers-for-enums property if it is not set yet. The tests cover the spec's "Creating" examples.
[]15. `GET /v1/payment-plans/{planId}`, with its OpenAPI annotations and the "Reading" examples. A test checks that anyone can read it: with no identity header, and with a `Requesting-Operator-Id` of a caller who is not an operator.
[]16. `GET /v1/payment-plans`: `ListPaymentPlansQueryValidator`, the optional operator header, the OpenAPI annotations and the list examples (amount, `status=ALL`).
[]17. `PATCH /v1/payment-plans/{planId}`: `RetirePaymentPlanRequest` and its validator, the OpenAPI annotations and the "Retiring" examples. Finish the layer.

## End to end, demo data and docs
[]18. End-to-end tests (package `e2e`), one per use case with its main error: create and read back, list with amount and `status=ALL`, retire, a caller who is not an operator can read a plan and the active list but gets 403 for `status=ALL`, creating and retiring, 409 for a duplicate code, and two simultaneous creations of the same code (one 201, one 409). They are written and approved, then run with `./mvnw verify -DskipUTs`.
[]19. Add `scripts/load-example-plans.sh` and its README section, and run it once against the local application.
[]20. Update the docs: the operator rule in ARCHITECTURE.md (AUTHORIZATION), `app.authorization.operator-ids` and the new endpoints in README.md, and the roadmap (`specs/ROADMAP.md`, feature 1: `aprBasisPoints` and the PATCH).
[]21. Last task: no `TODO` naming `LOAN_APP-2` is left, `./mvnw verify` passes (normal tests, detekt, Semgrep, end-to-end tests), the SonarQube gate passes, and the ticket state is set to FINISHED.
