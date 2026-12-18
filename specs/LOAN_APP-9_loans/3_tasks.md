# LOAN_APP-9: Tasks

How each task is done (`docs/WAY_OF_WORKING.md`, ADDING NEW FUNCTIONALITY):
* **Tests first.** Write the skeleton of the component and all the task's tests, run them to show they compile and fail,
  and wait for their approval before implementing. Approved tests are staged.
* **Then the implementation**, until all the tests pass and coverage is 100%. The changes are committed only when you say
  so.
* **Layers are finished** at the end of tasks 7, 9 and 12: the normal tests, JaCoCo at 100%, the SonarQube gate, detekt
  and Semgrep all pass. SonarQube is started with `./sonar up` if it is not running.
* **Until the repository exists** (tasks 8 and 9), each OUT port has a placeholder implementation that throws
  `UnsupportedOperationException`, with a `// TODO(<date>, Javier) LOAN_APP-9: implemented in Repositories` comment and
  a test that expects the exception. Task 9 replaces them and removes those tests.
* **Existing tests** change only with your permission. I ask before touching each group.
* Commits are `[LOAN_APP-9] ...` with `Change-Type: behavioral`, except the docs-only ones.

## Domain
[x]1. Add the subject `LOAN`, the `ProblemCode` `LOAN_NOT_FOUND` and `LoanNotFoundException` with its line of `refusalForLog` (the advice answers it with a placeholder until task 11), and the sentences of the loan's fields.
[x]2. Add the models `Loan`, `LoanInstallment`, `LoanStatus` and `InstallmentState`, with the computed totals. (`LoanValues` goes with its validator in task 3 and `NewLoan` with `SaveLoan` in task 4: a model that no code uses yet has nothing to test.)
[x]3. Add `LoanValues` and `LoanValidator` (amount greater than 0, start date not before today, all problems at once).
[x]4. Create a loan: the `CreateLoan` IN port, `NewLoan`, the `SaveLoan` OUT port with its placeholder, and `CreateLoanService` (order of the steps, the quote called with the start date or today, the request key, nothing saved on any failure, the log line).
[]5. List the loans of a user: the `ListLoans` IN port, the `FindLoansByUser` OUT port with its placeholder, and `ListLoansService`.
[]6. Get a loan: the `GetLoan` IN port, the `FindLoan` OUT port with its placeholder, and `GetLoanService` (missing or another user's: not found).
[]7. Domain finished: the layer's checks (no new code).

## Repository
[]8. Add `V5__create_loan.sql` and `repository/loan` entities and adapter: each CHECK and foreign key, and a null installment state.
[]9. `LoanRepository`: save a loan with its installments together (all or nothing), find by id, find by user newest first (same instant: by id). Remove the placeholders. Finish the layer.

## Controller
[]10. `POST /v1/users/{userId}/loans`: request (missing fields all at once, decimal amount, start date read as text), validator, adapter, response, `Location`, the answers it produces (user, merchant and plan not found, plan retired, outside limits, too small, key already used) and its OpenAPI annotations.
[]11. `GET /v1/users/{userId}/loans/{loanId}`, with the answer for "loan not found" (the last of the placeholder) and its OpenAPI annotations.
[]12. `GET /v1/users/{userId}/loans`, with its OpenAPI annotations. Finish the layer.

## End to end and docs
[]13. End-to-end tests (package `e2e`): create and read back a loan, a retry with the same key, a loan of another user, an installment with no state, the two requests at once and the failure that saves nothing. Written and approved, then run with `./mvnw verify`.
[]14. Update the docs: README (the new endpoints and who can call them), the roadmap (feature 7) and `specs/IMPORTANT_NOTES.md` (the installment states and that a loan is not recalculated). `docs/ARCHITECTURE.md` is not touched.
[]15. Last task: no `TODO` naming `LOAN_APP-9` is left, `./mvnw verify` passes, the SonarQube gate passes with no open issues, and the ticket state is set to FINISHED.
