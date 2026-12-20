# LOAN_APP-10: Design

How `1_spec.md` is built (`docs/ARCHITECTURE.md`). Money is in cents. There are two use cases, each finished through all
its layers before the next:

1. `DecideCredit`: a user asks for a decision. Nothing is saved.
2. `CreateLoan` (LOAN_APP-9) asks the same component for the decision, and refuses a declined one.

The decision reads the user and their loans through OUT ports that already exist (`FindUser`, `FindLoansByUser`), so this
ticket adds no OUT port, no table and no repository code.

## MODELS

    object CreditDecision
      - userId: Long
      - amount: Long                          (cents, the purchase asked for)
      - result: CreditDecisionResult
      - reasons: List of CreditDeclineReason  (empty when approved; every rule that failed, in the order of the table)

    enum CreditDecisionResult   APPROVED, DECLINED

    sealed interface CreditDeclineReason
      object AmountExceedsAvailableCredit
        - availableCredit: Long               (cents, the credit limit minus what is still to be paid; never below 0)
      object HasOverdueInstallment
      object TooManyActiveLoans
        - maxActiveLoans: Int                 (the number allowed)

    object CreditDecisionValues               (what the validator checks and the service receives)
      - amount: Long

    object MaxActiveLoans                     (how many active loans a user can have; as DefaultCreditLimit, it is
      - count: Int                             made by a configuration class from the properties)
                                              (greater than 0)

`Loan`, `LoanInstallment` and `InstallmentState` are used as they are. The wording of the null state of an installment
("not paid yet and not due") is a task of its own (`3_tasks.md`).

### Exceptions (all `DomainException`)

    object CreditDeclinedException
      - userId: Long
      - reasons: List of CreditDeclineReason  (at least one)

A decline is an answer when a decision is asked for (a value, `CreditDecision`), and a refusal when a loan is taken. The refusal
is an exception because every refusal of the project is one (a retired plan, an amount outside the limits, a used key),
so the advice answers and logs them all in the same way; it is not because a decline is rare.

Existing ones are reused: `ForbiddenException`, `ValidationFailedException`, `UserNotFoundException`.

### Validator
`CreditDecisionValidator` (domain/validators), with `Subject.CREDIT_DECISION` (new):

| Property | Rule | ViolationRule | Sentence |
|----------|------|---------------|----------|
| `amount` | greater than 0 | `NOT_GREATER_THAN` (`limit` 0) | The purchase amount must be greater than $0.00. |

The missing amount is the controller's ("Enter the purchase amount."), with `Subject.CREDIT_DECISION` wording in
`ViolationMessages`. No new `ViolationRule` and no new `FieldViolation.Code`.

## Rules (in `DecideCreditService`)
Over the user's loans with status `ACTIVE`, and `today` taken from the `Clock` (UTC):

| Reason | Is a reason when |
|--------|------------------|
| `AmountExceedsAvailableCredit` | `amount` > `creditLimit` - the sum of `total` of the installments whose state is not `PAID` (`NOT_PAID` or null) |
| `HasOverdueInstallment` | some installment has the state `NOT_PAID` and `dueDate` < `today` |
| `TooManyActiveLoans` | the user has `MaxActiveLoans` active loans or more (taking another one would be one too many) |

* The result is `APPROVED` when there is no reason, `DECLINED` otherwise. The reasons come in the order of the table.
* The available credit in the reason is `max(0, creditLimit - stillToPay)`.
* Loans of other statuses will not count when they exist (`specs/TODO.md`): every rule looks only at active loans.
* The rule `TooManyActiveLoans` counts the loans the user has now: 3 are allowed and the 4th is declined, so a user with 3 is
  declined and one with 2 is approved (`1_spec.md`, example 4).

## API
All under `/v1`, as the other user-owned resources: `Requesting-User-Id` must be the user of the path.

### GET /v1/users/{userId}/credit-decisions?amount=
Headers: `Requesting-User-Id` (number). It changes nothing, so it is a GET and has no `Idempotency-Key`.

    query
      - amount: text?         (cents; read as text so that a decimal such as 10.5 or "ten" is reported, as in the quote;
                               required)

    object CreditDecisionQuery   (the query once its text has been read, as QuoteQuery)
      - amount: Long

    object CreditDecisionResponse
      - userId: Long
      - amount: Long
      - result: String                       (APPROVED or DECLINED)
      - reasons: List of CreditReasonResponse

    object CreditReasonResponse
      - code: String                         (AMOUNT_EXCEEDS_AVAILABLE_CREDIT, HAS_OVERDUE_INSTALLMENT or
                                              TOO_MANY_ACTIVE_LOANS)
      - params: Map?                         (availableCredit for the first, maxActiveLoans for the third; left out
                                              when the reason has none)
      - message: String                      (a sentence to show as it is, written in the controller)

| OUT | Name | When |
|-----|------|------|
| 200 | OK | `CreditDecisionResponse`, approved or declined. |
| 400 | `VALIDATION_FAILED` | Header or amount missing; the amount is not a number; the amount is not greater than 0. |
| 403 | `FORBIDDEN` | `userId` is not the requesting user's. |
| 404 | `USER_NOT_FOUND` | "We could not find that user." |

### POST /v1/users/{userId}/loans (LOAN_APP-9): one more answer
| OUT | Name | When |
|-----|------|------|
| 422 | `CREDIT_DECLINED` | "The loan was not approved." followed by the sentence of each reason. Its `reasons` property has the list, as the response above. Nothing is saved and its key is not used. |

New `ProblemCode`: `CREDIT_DECLINED` (422).

The sentences of the reasons are written once, in the controller, and used by both answers (`ViolationMessages`' sibling:
`CreditReasonMessages`):

| Reason | Sentence |
|--------|----------|
| `AMOUNT_EXCEEDS_AVAILABLE_CREDIT` | The purchase amount is more than your available credit of $1,000.00. |
| `HAS_OVERDUE_INSTALLMENT` | You have an installment that is overdue. |
| `TOO_MANY_ACTIVE_LOANS` | You already have 3 active loans, the most allowed. |

### Reading the request
One controller per endpoint: `GetCreditDecisionController`, with `CreditDecisionQueryValidator` (the missing amount and the
amount that is not a number, as `QuoteQueryValidator`), and a `CreditDecisionAdapter` (query to `CreditDecisionValues`,
`CreditDecision` to response). Order, as in the loan: the
headers (Spring), the request validator, then the service. `CreateLoanController` changes only in its documentation.

## Ports
| IN port | Input | Output |
|---------|-------|--------|
| `DecideCredit` | `requestingUserId`, `userId`, `CreditDecisionValues` | `decision: CreditDecision` |

Used by `CreateLoanService` and by the new controller. No new OUT ports: `FindUser` (the credit limit) and `FindLoansByUser`
(loans with their installments, already ordered) are enough. A user with many loans is read whole: there is no paging
(LOAN_APP-9).

## Services
* `DecideCreditService` (read-only transaction):
  1. `userAuthorization.requireSelf(requestingUserId, userId)`.
  2. Validate `CreditDecisionValues` (`ValidationFailedException(Subject.CREDIT_DECISION, ...)`).
  3. `FindUser`, or `UserNotFoundException`.
  4. `FindLoansByUser`; apply the rules; build the `CreditDecision`.
  5. Log it: INFO `Credit decision for user {}: APPROVED` or WARN `Credit decision for user {}: DECLINED, {reasons}`
     (ids and codes only, never amounts of money in the text, as in LOAN_APP-9).
* `CreateLoanService` (changed): after the quote (step 5 of LOAN_APP-9, so the user, the merchant, the plan and the amount
  are accepted first) it calls `DecideCredit` with the requesting user, the user and the loan's amount. If the result is
  `DECLINED` it throws `CreditDeclinedException`. The rest does not change. The exception rolls back the transaction, the key
  is not marked, and nothing is saved.
  * `DecideCredit` validates and authorizes again: with the same user and amount that `CreateLoan` has already accepted,
    that cannot fail.
  * `DecideCredit` is added to `CreateLoanDependencies`.

## Authorization
`UserAuthorization.requireSelf` as it is.

## Configuration
`app.credit.max-active-loans` (default 3) in a `CreditProperties` data class, as `UserProperties`, and a
`CreditConfiguration` that creates the `MaxActiveLoans` bean from it, so the domain does not read properties.

## Logging
* The decision logs itself, as above, in `DecideCreditService`. In loan creation a decline writes that WARN line and then the
  refusal line of the advice (`CREDIT_DECLINED`, user id, the codes of the reasons): two lines about two things (what was
  decided, and what was answered).
* `CreditDeclinedException` gets its branch in `refusalForLog` (it does not compile without it).

## Documentation
OpenAPI annotations on the new controller and its DTOs, with every answer of the tables above, and the 422 added to the loan
creation.

## What changes in what exists
* `CreateLoanService` tests and `CreateLoanDependencies` (one more dependency), and the advice's tests (a new exception): to
  be changed only with permission (GOLDEN RULE), when the task reaches them.
* `docs/ARCHITECTURE.md`: no decision changes. `specs/ROADMAP.md`: feature 4 is a GET (it changes nothing).
