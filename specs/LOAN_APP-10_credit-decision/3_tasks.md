# LOAN_APP-10: Tasks

How each task is done (`docs/WAY_OF_WORKING.md`, ADDING NEW FUNCTIONALITY):
* **Tests first.** Write the skeleton of the component and all the task's tests, run them to show they compile and fail,
  and wait for their approval before implementing. Approved tests are staged.
* **Then the implementation**, until all the tests pass and coverage is 100%. The changes are committed only when you say
  so.
* **Use cases one at a time**: first the decision (tasks 1 to 5), then taking a loan with it (tasks 6 to 8). Each is
  finished through its domain, controller and end-to-end test before the next one starts, with the whole suite
  (`./mvnw verify`) and the gates (SonarQube, detekt, Semgrep) passing.
* **There is no repository layer** in this ticket: the decision reads through `FindUser` and `FindLoansByUser`, which
  exist, so no OUT port gets a placeholder.
* **Layers are finished** at the end of each layer's last task (3, 4, 6 and 7): the normal tests, JaCoCo at 100%, the
  SonarQube gate, detekt and Semgrep all pass. SonarQube is started with `./sonar up` if it is not running.
* **Existing tests** change only with your permission (GOLDEN RULE). I ask before touching each group: the tests of
  `CreateLoanService` and of the exception handler (tasks 6 and 7), and the shared end-to-end helpers if a task needs one
  changed (adding a new helper, e.g. to set an installment's state in the database, is not changing one).
* Commits are `[LOAN_APP-10] ...` with `Change-Type: behavioral`, except the docs-only ones and the wording task, which is
  structural.

## Ask for a decision
[x]1. Domain: the subject `CREDIT_DECISION`, `CreditDecisionValues` and `CreditDecisionValidator` (amount greater than 0), with the sentence of its violation.
[x]2. Domain: `MaxActiveLoans`, `CreditProperties` (`app.credit.max-active-loans`, default 3) and `CreditConfiguration`, which creates the bean.
[x]3. Domain: the models `CreditDecision`, `CreditDecisionResult` and `CreditDeclineReason`, the `DecideCredit` IN port and `DecideCreditService`: the order of the steps (authorization, validation, user), each of the three rules on its own and together (the examples of `1_spec.md`), the limits (an installment due today is not overdue, the 4th loan is declined, the amount equal to the available credit is approved), paid, not paid and empty states, the available credit never below 0, and the log line. Finish the layer.
[x]4. Controller: `GET /v1/users/{userId}/credit-decisions?amount=`: query validator (missing amount, not a number), adapter, `CreditDecisionResponse` and `CreditReasonMessages`, the answers it produces (forbidden, user not found, invalid amount) and its OpenAPI annotations. Finish the layer.
[x]5. End to end: the approved and declined examples of `1_spec.md` (examples 1 to 6) with the loans and installment states set in the database, nothing is saved, another user's decision is refused, and the errors of example 8. Written and approved, then `./mvnw verify` and the gates pass before the next use case.

## Take a loan with the decision
[x]6. Domain: `CreditDeclinedException`, `DecideCredit` in `CreateLoanDependencies`, and `CreateLoanService` asking for the decision after the quote: the order of the problems (the decision is last), a decline saves nothing and does not use up the key, an approval changes nothing else. Existing tests of `CreateLoanService` change only with your permission. Finish the layer.
[x]7. Controller: the `ProblemCode` `CREDIT_DECLINED` (422), its answer in the advice (the sentences of every reason, and `reasons` with their codes and params), its line of `refusalForLog`, and the 422 in the OpenAPI annotations of the loan creation. Existing tests of the advice change only with your permission. Finish the layer.
[x]8. End to end: example 7 of `1_spec.md` (a loan refused with its reasons, nothing saved, the same key accepted afterwards) and the order against the plan's errors (the last paragraph of example 8). Then `./mvnw verify` and the gates pass.

## Wording and docs
[x]9. Wording only (structural, no behavior): the null state of an installment means "not paid yet and not due", in `InstallmentEntity`, `InstallmentState`, `LoanInstallment`, the description in `LoanResponse` and the LOAN_APP-9 spec and design. Before touching a comment or description that a test asserts, I ask. The comment of `V5__create_loan.sql` stays: Flyway's checksum of an applied migration includes its comments.
[x]10. Update the docs: README (the new endpoint and who can call it), the roadmap (feature 4 and 7) and `specs/IMPORTANT_NOTES.md` if they differ from what was built. `docs/ARCHITECTURE.md` is not touched.
[x]11. Last task: no `TODO` naming `LOAN_APP-10` is left, `./mvnw verify` passes, the SonarQube gate passes with no open issues, and the ticket state is set to FINISHED.
