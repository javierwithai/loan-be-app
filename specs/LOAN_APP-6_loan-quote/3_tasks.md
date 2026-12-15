# LOAN_APP-6: Tasks

How each task is done (`docs/WAY_OF_WORKING.md`, ADDING NEW FUNCTIONALITY):
* **Tests first.** Write the skeleton of the component (signatures whose bodies throw `UnsupportedOperationException`)
  and all the task's tests, from the spec and the design. Run them to show they compile and fail. They are reviewed,
  adjusted and approved, and then staged (`git add`).
* **Then the implementation**, until all the tests pass and coverage is 100%. The changes are neither staged nor
  committed, so you can check that no test changed. They are committed only when you say so.
* **Layers are finished** at the end of tasks 6, 7 and 9: the normal tests, JaCoCo at 100%, the SonarQube gate
  (`./sonar report`), detekt and Semgrep all pass. SonarQube is started with `./sonar up` if it is not running.
* **Until the repository exists** (task 6), `FindPaymentPlanByCode` has a placeholder in `PaymentPlanRepository`, so the
  application still starts: it throws `UnsupportedOperationException`, carries a
  `// TODO(<date>, Javier) LOAN_APP-6: implemented in Repositories` comment and has a test that expects the exception.
  Task 7 replaces it and removes that test.
* **Existing tests** change only with your permission, and only where a new sealed exception or a new code makes them stop
  compiling or checking what they checked. I ask before touching each group.
* Commits are `[LOAN_APP-6] ...` with `Change-Type: behavioral`, except the docs-only one.

## Domain
[x]1. Add `ViolationRule.NOT_IN_THE_PAST` (with its `FieldViolation.Code`, its sentence and the labels `plan` and `startDate`, which the existing `ViolationMessagesTest` needs), the three `ProblemCode` values, the lines of `refusalForLog` and the four domain exceptions, which the advice answers with a placeholder until task 8: `PaymentPlanCodeNotFoundException`, `PaymentPlanRetiredException`, `AmountNotAllowedForPlanException` (with the plan's limits) and `AmountTooSmallForPlanException`.
[x]2. Add the models `LoanQuote` and `QuoteInstallment`, with their computed totals.
[x]3. `LoanScheduleCalculator`, the due dates: every 2 weeks (14 days after the start date, then every 14), and monthly (the last day of each month, the 15-day rule and `postponedFrom`), with the spec's examples, February in a leap and a normal year, 14, 15 and 0 days left, and December to January.
[x]4. `LoanScheduleCalculator`, the money: the rate of a period, the installment amount (with and without interest), the interest and the part that pays the purchase of each installment, the last installment, the totals, and `AmountTooSmallForPlanException`. Every example of the spec, exact half cents, `$100.01` in 4, 1 and 60 installments, and the same inputs twice.
[x]5. Add `QuoteValidator`: the amount greater than 0 and the start date not in the past, all problems at once.
[x]6. The `QuoteLoan` IN port, the `FindPaymentPlanByCode` OUT port with its placeholder, and `QuoteLoanService`: validate, find the plan, refuse a retired plan and an amount outside its limits (one cent inside and outside), calculate, and the default start date from the clock. Finish the layer.

## Repository
[x]7. Implement `FindPaymentPlanByCode` with `findByCode` in `PaymentPlanJpaRepository` (found, not found, other case, several plans); remove its placeholder and test. Finish the layer.

## Controller
[x]8. The advice's answers for the four new exceptions (the `params` of the amount one), replacing the placeholder of task 1 and its test. New test classes only, except where the existing ones need permission.
[x]9. `GET /v1/quotes`: `QuoteQueryValidator` (text read, all unreadable inputs at once), `QuoteAdapter`, the answer objects with the notice and its sentence, `QuoteLoanController` and its OpenAPI annotations. The tests cover every row of the OUT table and of the 400 table of the design, no header needed, and a header ignored. Finish the layer.

## End to end and docs
[x]10. End-to-end tests (package `e2e`): examples 1 to 4 of the spec through real HTTP and MySQL, the notice, each refusal, a quote that leaves the tables untouched, and a caller who is not an operator. They are written and approved, then run with `./mvnw verify -DskipUTs`.
[x]11. Update the docs: README (the new endpoint and who can call it), `docs/ARCHITECTURE.md` (an answer can carry `notices`, like `errors`), and the roadmap (feature 3: `aprBasisPoints`, the notice, the order of the problems).
[x]12. Last task: no `TODO` naming `LOAN_APP-6` is left, `./mvnw verify` passes (normal tests, detekt, Semgrep, end-to-end tests), the SonarQube gate passes with no open issues, and the ticket state is set to FINISHED.
