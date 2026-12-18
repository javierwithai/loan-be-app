# LOAN_APP-9: Tasks

How each task is done (`docs/WAY_OF_WORKING.md`, ADDING NEW FUNCTIONALITY):
* **Tests first.** Write the skeleton of the component and all the task's tests, run them to show they compile and fail,
  and wait for their approval before implementing. Approved tests are staged.
* **Then the implementation**, until all the tests pass and coverage is 100%. The changes are committed only when you say
  so.
* **Use cases one at a time** (`docs/WAY_OF_WORKING.md`): tasks 1 to 3 are what every use case shares; then each use case
  is finished through its domain, repository, controller and end-to-end test before the next one starts, with the whole
  suite (`./mvnw verify`) and the gates (SonarQube, detekt, Semgrep) passing.
* **Layers are finished** at the end of each layer's last task (4 to 6, 8 to 10 and 12 to 14): the normal tests, JaCoCo at 100%, the SonarQube gate, detekt
  and Semgrep all pass. SonarQube is started with `./sonar up` if it is not running.
* **Until its repository task**, each OUT port has a placeholder implementation that throws `UnsupportedOperationException`,
  with a `// TODO(<date>, Javier) LOAN_APP-9: implemented in Repositories` comment and a test that expects the
  exception. The use case's repository task replaces it and removes that test.
* **Existing tests** change only with your permission. I ask before touching each group.
* Commits are `[LOAN_APP-9] ...` with `Change-Type: behavioral`, except the docs-only ones.

## What every use case shares
[x]1. Add the subject `LOAN`, the `ProblemCode` `LOAN_NOT_FOUND` and `LoanNotFoundException` with its line of `refusalForLog`, its answer in the advice, and the sentences of the loan's fields.
[x]2. Add the models `Loan`, `LoanInstallment`, `LoanStatus` and `InstallmentState`, with the computed totals. (`LoanValues` goes with its validator in task 3 and `NewLoan` with `SaveLoan` in task 4: a model that no code uses yet has nothing to test.)
[x]3. Add `LoanValues` and `LoanValidator` (amount greater than 0, start date not before today, all problems at once).

## Create a loan
[x]4. Domain: the `CreateLoan` IN port, `NewLoan`, the `SaveLoan` OUT port with its placeholder, and `CreateLoanService` (order of the steps, the quote called with the start date or today, the request key, nothing saved on any failure, the log line).
[x]5. Repository: `V5__create_loan.sql` and the `repository/loan` entities and adapter: each CHECK and foreign key, a null installment state, and `LoanRepository.save` of a loan with its installments together (all or nothing). Remove the `SaveLoan` placeholder and its test. Finish the layer (it runs the checks of tasks 1 to 4 too).
[x]6. Controller: `POST /v1/users/{userId}/loans`: request (missing fields all at once, decimal amount, start date read as text), validator, adapter, response, `Location`, the answers it produces (user, merchant and plan not found, plan retired, outside limits, too small, key already used) and its OpenAPI annotations. Finish the layer.
[x]7. End to end: create and read the loan from the database, a retry with the same key, two requests at once, and a failure that saves nothing. Written and approved, then `./mvnw verify` and the gates pass before the next use case.

## List the loans of a user
[x]8. Domain: the `ListLoans` IN port, the `FindLoansByUser` OUT port with its placeholder, and `ListLoansService`.
[x]9. Repository: find by user, newest first (same instant: by id). Remove the placeholder and its test. Finish the layer.
[x]10. Controller: `GET /v1/users/{userId}/loans` with its OpenAPI annotations. Finish the layer.
[x]11. End to end: a user lists their loans (newest first), another user's loans are refused, and a user with none gets an empty list. Then `./mvnw verify` and the gates pass.

## Get a loan
[x]12. Domain: the `GetLoan` IN port, the `FindLoan` OUT port with its placeholder, and `GetLoanService` (missing or another user's: not found).
[x]13. Repository: find by id. Remove the placeholder and its test. Finish the layer.
[x]14. Controller: `GET /v1/users/{userId}/loans/{loanId}`, with the answer for "loan not found" and its OpenAPI annotations. Finish the layer.
[x]15. End to end: a user reads their loan with its installments (state empty), another user's loan is not found. Then `./mvnw verify` and the gates pass.

## Docs and close
[x]16. Update the docs: README (the new endpoints and who can call them), the roadmap (feature 7) and `specs/IMPORTANT_NOTES.md` (the installment states and that a loan is not recalculated). `docs/ARCHITECTURE.md` is not touched.
[x]17. Last task: no `TODO` naming `LOAN_APP-9` is left, `./mvnw verify` passes, the SonarQube gate passes with no open issues, and the ticket state is set to FINISHED.
