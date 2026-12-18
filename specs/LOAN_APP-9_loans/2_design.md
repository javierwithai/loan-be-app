# LOAN_APP-9: Design

DRAFT: to be reviewed. How `1_spec.md` is built (`docs/ARCHITECTURE.md`). Money is in cents. A loan is created by calling
the existing quote (`QuoteLoan`, LOAN_APP-6), so the schedule is the quote's, and the request key of LOAN_APP-8 makes the
creation safe to repeat.

## MODELS

    object Loan
      - id: Long
      - userId: Long
      - merchantId: Long
      - amount: Long                    (cents, the purchase)
      - startDate: LocalDate            (the day the loan starts; the first due date is counted from it)
      - planCode: String                (a copy of the plan's terms as they were: they never change)
      - frequency: PlanFrequency
      - aprBasisPoints: Int
      - status: LoanStatus
      - installments: List of LoanInstallment    (in order)
      - createdAt: Instant              (UTC, whole seconds)
      - totalInterest: Long             (computed: the sum of the installments)
      - totalToPay: Long                (computed)

    object LoanInstallment
      - number: Int                     (from 1)
      - dueDate: LocalDate
      - principal: Long
      - interest: Long
      - total: Long                     (computed: principal + interest)
      - state: InstallmentState?        (null: no meaningful state; the simulation sets it later)

    enum LoanStatus          ACTIVE     (PAID_OFF and REFUNDED: specs/TODO.md)
    enum InstallmentState    PAID, NOT_PAID

    object LoanValues        (what the validator checks and the service receives)
      - merchantId: Long
      - amount: Long
      - planCode: String
      - startDate: LocalDate?    (null: today, from the Clock when the request arrives)

    object NewLoan           (what is saved; the repository gives it its id)
      - userId: Long
      - merchantId: Long
      - amount: Long
      - startDate: LocalDate
      - planCode: String
      - frequency: PlanFrequency
      - aprBasisPoints: Int
      - status: LoanStatus
      - installments: List of LoanInstallment
      - createdAt: Instant

`LoanQuote.postponedFrom` is not kept: the first installment already carries its due date.

### Exceptions (all `DomainException`)

    object LoanNotFoundException       - loanId: Long

Existing ones are reused: `UserNotFoundException`, `MerchantNotFoundException`, `PaymentPlanCodeNotFoundException`,
`PaymentPlanRetiredException`, `AmountNotAllowedForPlanException`, `AmountTooSmallForPlanException`,
`OperationAlreadyPerformedException`, `ForbiddenException`, `ValidationFailedException`.

### Validator
`LoanValidator` (domain/validators), with `Subject.LOAN` (new):

| Property | Rule | ViolationRule | Sentence |
|----------|------|---------------|----------|
| `amount` | greater than 0 | `NOT_GREATER_THAN` (`limit` 0) | The purchase amount must be greater than $0.00. |
| `startDate` | not before today | `NOT_IN_THE_PAST` | The start date cannot be in the past. |

The request key is validated together, by `IdempotencyComponent`, as in `RegisterMerchantService`. `validate` receives today (from the `Clock`), as `QuoteValidator` does. The missing fields are
the controller's (`Choose a merchant.`, `Enter the purchase amount.`, `Enter the payment plan.`) with `Subject.LOAN`
wording in `ViolationMessages`.

## API
All under `/v1`. The loan belongs to the user of the path, as every user-owned resource (ARCHITECTURE.md, ROUTE
DEFINITION): `Requesting-User-Id` must be that user. The roadmap's `POST /v1/loans` is therefore
`POST /v1/users/{userId}/loans`.

### POST /v1/users/{userId}/loans
Headers: `Requesting-User-Id` (number), `Idempotency-Key`.

    object CreateLoanRequest
      - merchantId: Long?
      - amount: Decimal?      (cents; a decimal so that 10.5 is told from 10, as the age was)
      - plan: String?         (the plan's code, case-insensitive as in the quote)
      - startDate: String?    (yyyy-mm-dd, read as text so that an invalid one is reported with the rest; optional)

(All nullable so that a missing one can be told apart; all are required. An amount that is not a number is `INVALID`.)

    object LoanResponse
      - id: Long
      - userId: Long
      - merchantId: Long
      - amount: Long
      - startDate: LocalDate
      - plan: String                  (the real code)
      - frequency: PlanFrequencyDto
      - aprBasisPoints: Int
      - status: String
      - installments: List of LoanInstallmentResponse
      - totalInterest: Long
      - totalToPay: Long
      - createdAt: Instant

    object LoanInstallmentResponse
      - number: Int
      - dueDate: LocalDate
      - principal: Long
      - interest: Long
      - total: Long
      - state: String?        (PAID, NOT_PAID or null)

| OUT | Name | When |
|-----|------|------|
| 201 | Created | `LoanResponse`, `Location: /loan-app/v1/users/{userId}/loans/{loanId}` |
| 400 | `VALIDATION_FAILED` | Header, body or field missing or unreadable (the start date is not a date); the amount is not greater than 0; the start date is before today. |
| 403 | `FORBIDDEN` | `userId` is not the requesting user's. |
| 404 | `USER_NOT_FOUND` | "We could not find that user." |
| 404 | `MERCHANT_NOT_FOUND` | "We could not find that merchant." |
| 404 | `PLAN_NOT_FOUND` | "We could not find that payment plan." |
| 409 | `OPERATION_ALREADY_PERFORMED` | "The operation has already been performed." |
| 422 | `PLAN_RETIRED`, `AMOUNT_NOT_ALLOWED_FOR_PLAN`, `AMOUNT_TOO_SMALL_FOR_PLAN` | As in the quote. |

### GET /v1/users/{userId}/loans
Newest first (`createdAt` descending, then `id` descending).

| OUT | Name | When |
|-----|------|------|
| 200 | OK | `List of LoanResponse` (empty when there are none) |
| 400 | `VALIDATION_FAILED` | Header missing; header or id not a number. |
| 403 | `FORBIDDEN` | `userId` is not the requesting user's. |

### GET /v1/users/{userId}/loans/{loanId}
| OUT | Name | When |
|-----|------|------|
| 200 | OK | `LoanResponse` |
| 400 | `VALIDATION_FAILED` | Header missing; header or an id not a number. |
| 403 | `FORBIDDEN` | `userId` is not the requesting user's. |
| 404 | `LOAN_NOT_FOUND` | "We could not find that loan." It does not exist, or it is another user's. |

New `ProblemCode`: `LOAN_NOT_FOUND` (404).

### Reading the request
* One controller per endpoint (`CreateLoanController`, `ListLoansController`, `GetLoanController`), with
  `CreateLoanRequestValidator` for the missing fields and a `LoanAdapter`.
* The order of the spec is the one of ARCHITECTURE.md: the headers (Spring), the request validator, then the service.
* `CreateLoanRequestValidator` refuses a decimal amount as `INVALID` ("The purchase amount must be a number." for a
  non-number; the quote's wording).

## Ports
| IN port | Input | Output |
|---------|-------|--------|
| `CreateLoan` | `requestingUserId`, `userId`, `LoanValues`, `idempotencyKey` | `loan: Loan` |
| `ListLoans` | `requestingUserId`, `userId` | `loans: List of Loan` |
| `GetLoan` | `requestingUserId`, `userId`, `loanId` | `loan: Loan` |

| OUT port | Input | Output |
|----------|-------|--------|
| `SaveLoan` | `NewLoan` | `loan: Loan` (with its id). Saves the loan and its installments together. |
| `FindLoansByUser` | `userId` | `loans: List of Loan`, newest first |
| `FindLoan` | `loanId` | `loan: Loan?` |

`FindUser`, `FindMerchant` and `FindPaymentPlanByCode` already exist.

## Services (one per IN port)
* `CreateLoanService` (`@Transactional`):
  1. `userAuthorization.requireSelf(requestingUserId, userId)`.
  2. Take today from the `Clock`. Validate `LoanValues` and the key together (`ValidationFailedException(Subject.LOAN, ...)`).
  3. `idempotency.requireNotPerformed(key)`.
  4. `FindUser`, or `UserNotFoundException`; `FindMerchant`, or `MerchantNotFoundException`.
  5. `QuoteLoan` with the plan code, the amount and the start date (the one given, or today from the `Clock`): the plan
     errors come from it.
  6. Build `NewLoan` from the quote (`ACTIVE`, installments with no state, `Instant.now(clock)`); `SaveLoan`.
  7. `idempotency.markPerformed(key)`; log; return.
  A failure at any step rolls everything back, so no loan is left without installments.
* `ListLoansService` (read-only): `requireSelf`; `FindLoansByUser`.
* `GetLoanService` (read-only): `requireSelf`; `FindLoan`; if it is missing or its `userId` differs, `LoanNotFoundException`.

The credit decision (LOAN_APP-10) will be called between steps 4 and 5; nothing is built for it now.

## Authorization
`UserAuthorization.requireSelf` as it is.

## Repository (`repository/loan`)
* `V5__create_loan.sql`, two tables (all `NOT NULL` unless it says otherwise):

      table loan
        - id: BIGINT                  (primary key, auto increment)
        - user_id: BIGINT             (foreign key to user)
        - merchant_id: BIGINT         (foreign key to merchant)
        - amount: BIGINT              (check: greater than 0)
        - start_date: DATE
        - plan_code: VARCHAR(40)
        - frequency: VARCHAR(16)
        - apr_basis_points: INT
        - status: VARCHAR(16)
        - created_at: DATETIME        (UTC, whole seconds)
        index (user_id, created_at)

      table installment
        - loan_id: BIGINT             (foreign key to loan; with number, the primary key)
        - number: INT
        - due_date: DATE
        - principal: BIGINT           (check: greater than 0)
        - interest: BIGINT            (check: 0 or more)
        - state: VARCHAR(16)?         (nullable: PAID, NOT_PAID or none; the simulation records it here)

* `LoanEntity` with its `InstallmentEntity` list (cascade all, ordered by number), and a `LoanEntityAdapter`. Entities
  never leave the repository.

## Logging
* `Loan {} created for user {} with merchant {}` at INFO, by `CreateLoanService`. Never amounts of money in text beyond
  what the line already says; reading and listing do not log.
* Refusals by the advice: `LOAN_NOT_FOUND` gets its branch in `refusalForLog`.

## Documentation
OpenAPI annotations on the three controllers and their DTOs, with every answer of the tables above.
