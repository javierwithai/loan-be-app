# LOAN_APP-6: Design

How `1_spec.md` is reached and built (`docs/ARCHITECTURE.md`). Objects are written in a small pseudo-language: `object`,
then `- name: Type` for each field, and `?` marks what is optional. Money is in cents and dates are `LocalDate`.

## MODELS

New, in `domain/model`. They are plain: no framework, only JDK types and other models. Existing models change nothing:
`PaymentPlan` is read, not modified.

```
object LoanQuote
  - amount: Long                          // the purchase
  - planCode: String
  - frequency: PlanFrequency
  - aprBasisPoints: Int
  - startDate: LocalDate
  - installments: List of QuoteInstallment
  - postponedFrom: LocalDate?             // the due date the first installment would have had without the
                                          // 15-day rule; empty when the rule did not apply
  - totalInterest: Long                   // computed: the sum of installments.interest
  - totalToPay: Long                      // computed: the sum of installments.total

object QuoteInstallment
  - number: Int                           // from 1
  - dueDate: LocalDate
  - principal: Long                       // the part that pays the purchase
  - interest: Long
  - total: Long                           // computed: principal + interest
```

### Other additions to the domain
```
rule NOT_IN_THE_PAST                      // added to ViolationRule: the value is a date before today

object DomainViolation                    // unchanged
  - property: String
  - rule: ViolationRule
  - params: Map of String to Any

// exceptions, all of them DomainException, so the advice has to answer each one
object PaymentPlanCodeNotFoundException
  - code: String                          // no plan has it
object PaymentPlanRetiredException
  - code: String
object AmountNotAllowedForPlanException
  - code: String
  - minAmount: Long
  - maxAmount: Long
object AmountTooSmallForPlanException
  - code: String

object QuoteValidator                     // domain/validators, a @Component with no state
  validate(amount: Long, startDate: LocalDate?, today: LocalDate)
    // amount greater than 0 (NOT_GREATER_THAN, limit 0); startDate not before today (NOT_IN_THE_PAST); all at once
```

### The calculation
A plain class in `domain/services`, with no dependencies and no state, injected into the service. It does rules 4 to 10 of
the spec.

```
object LoanScheduleCalculator
  quote(plan: PaymentPlan, amount: Long, startDate: LocalDate): LoanQuote
    // throws AmountTooSmallForPlanException; does not look at the plan's limits or status
```

All decimal arithmetic is `BigDecimal` with `MathContext.DECIMAL128` (34 significant digits). Every rounding to cents is half up.

1. **Rate per period** `r = aprBasisPoints / 10000 / 26` for `BIWEEKLY`, `/ 12` for `MONTHLY`.
2. **Installment amount** `payment`: `round(amount / n)` if `r` is 0, otherwise `round(amount × r / (1 − (1 + r)^−n))`.
3. **Due dates**
   * `BIWEEKLY`: `startDate + 14 × k days`, for `k = 1..n`.
   * `MONTHLY`: let `last` be the last day of the start date's month. If `last − startDate ≥ 15` days, the first date is
     `last`; otherwise it is the last day of the next month and `postponedFrom = last`. Each next date is the last day of
     the following month.
4. **For each installment `k = 1..n`**, with `balance` the principal still unpaid (it starts as `amount`):
   `interest = round(balance × r)`; `principal = payment − interest`, but for `k = n` it is `balance`; then
   `balance = balance − principal`.
5. **Too small** (rule 10): if any `principal` is 0 or less, it throws `AmountTooSmallForPlanException`.

## API

### ENDPOINT
```
GET /loan-app/v1/quotes?amount=<cents>&plan=<plan code>&startDate=<yyyy-mm-dd>
```

```
object QuoteQuery                         // the query parameters, read as text
  - amount: String                        // integer, in cents. Required
  - plan: String                          // the code of the plan. Required
  - startDate: String?                    // yyyy-mm-dd; today (UTC, from the injected Clock) when it is not given
```
They are read as text so that all the unreadable ones are reported together, and not only the first one Spring finds.
The lookup of the plan by `plan` is case-insensitive, because the code column is (`pay_in_4` finds `PAY_IN_4`): the
answer has the real code.

* **Body:** none.
* **Headers:** none. The endpoint is public (rule 13 of the spec): no `Requesting-User-Id` is needed, and one that comes
  is ignored (it is only written in the log line of the call).
* **Content type of the answer:** `application/json`, or `application/problem+json` for an error.

### OUT

| Status | Name | When | Body |
|--------|------|------|------|
| 200 | Success | The schedule could be calculated. | `QuoteResponse`, below. |
| 400 | Validation failed (`VALIDATION_FAILED`) | `amount` or `plan` is missing, `amount` is not a number, `startDate` is not a date, `amount` is not greater than 0, or `startDate` is in the past. | Problem Details with `errors`, as in `docs/ARCHITECTURE.md` (ERRORS): table below. |
| 404 | Not found (`PLAN_NOT_FOUND`) | No plan has that code. | Problem Details. `detail`: "We could not find that payment plan." |
| 422 | Plan retired (`PLAN_RETIRED`) | The plan is retired. | Problem Details. `detail`: "This plan is not offered any more." |
| 422 | Amount not allowed (`AMOUNT_NOT_ALLOWED_FOR_PLAN`) | The amount is below the plan's minimum or above its maximum. | Problem Details. `detail`: "This plan accepts purchases from $50.00 to $1,000.00." (the plan's limits), and `params`: `{ "minAmount": 5000, "maxAmount": 100000 }`. |
| 422 | Too small (`AMOUNT_TOO_SMALL_FOR_PLAN`) | An installment would pay 0 or less of the purchase. | Problem Details. `detail`: "The purchase is too small to split with this plan." |

The new `ProblemCode` values are `PLAN_RETIRED`, `AMOUNT_NOT_ALLOWED_FOR_PLAN` and `AMOUNT_TOO_SMALL_FOR_PLAN`, all 422. Only
`AMOUNT_NOT_ALLOWED_FOR_PLAN` has `params`: a Problem Details extension, next to `code`, with the limits in cents, so the
webapp can word the error itself.

The `errors` of the 400 (`field`, `code`, `params` and `message`, as already defined):

| `field` | `code` | When |
|---------|--------|------|
| `amount` | `REQUIRED` / `NOT_A_NUMBER` / `NOT_GREATER_THAN` (`params`: `{ "limit": 0 }`) | missing / not a number / 0 or less |
| `plan` | `REQUIRED` | missing |
| `startDate` | `INVALID` / `NOT_IN_THE_PAST` | not a date / before today |

New labels for `ViolationMessages`: `plan` is "payment plan" and `startDate` is "start date". `NOT_IN_THE_PAST` reads "The start
date cannot be in the past." The `amount` field keeps "purchase amount".

### The answer (200)
```
object QuoteResponse
  - amount: Long                          // cents
  - plan: String                          // the plan's code
  - frequency: String                     // BIWEEKLY or MONTHLY
  - aprBasisPoints: Int
  - startDate: String                     // yyyy-mm-dd
  - installments: List of QuoteInstallmentResponse
  - totalInterest: Long
  - totalToPay: Long
  - notices: List of NoticeResponse       // always there; empty when there is nothing to say

object QuoteInstallmentResponse
  - number: Int
  - dueDate: String                       // yyyy-mm-dd
  - principal: Long
  - interest: Long
  - total: Long

object NoticeResponse                     // like an entry of errors
  - code: String                          // FIRST_INSTALLMENT_POSTPONED
  - params: Map of String to String       // dueDate and postponedFrom, yyyy-mm-dd
  - message: String                       // a sentence to show as it is
```

For example, `GET /loan-app/v1/quotes?amount=30000&plan=MONTHS_3&startDate=2026-03-20`:
```json
{
  "amount": 30000, "plan": "MONTHS_3", "frequency": "MONTHLY", "aprBasisPoints": 0, "startDate": "2026-03-20",
  "installments": [
    { "number": 1, "dueDate": "2026-04-30", "principal": 10000, "interest": 0, "total": 10000 },
    { "number": 2, "dueDate": "2026-05-31", "principal": 10000, "interest": 0, "total": 10000 },
    { "number": 3, "dueDate": "2026-06-30", "principal": 10000, "interest": 0, "total": 10000 }
  ],
  "totalInterest": 0,
  "totalToPay": 30000,
  "notices": [
    { "code": "FIRST_INSTALLMENT_POSTPONED",
      "params": { "dueDate": "2026-04-30", "postponedFrom": "2026-03-31" },
      "message": "Your first payment is due on April 30, 2026 and not on March 31, 2026, because it is a policy of the company not to charge the first installment in the current month if there are less than 15 days left in the month." }
  ]
}
```
The sentence is written in the controller (it is presentation, like the messages of `errors`), with the two dates.

### Order of the checks
The three groups of the spec, each reported all at once, in this order (`docs/ARCHITECTURE.md`: the controller's problems
come before the domain's).
1. The controller reports what is missing, what is not a number and what is not a date.
2. The service: `QuoteValidator` (`amount > 0`, `startDate` not in the past).
3. The plan by code: `PaymentPlanCodeNotFoundException`; `PaymentPlanRetiredException` if it is retired;
   `AmountNotAllowedForPlanException` if the amount is outside its limits.
4. The calculation: `AmountTooSmallForPlanException`.

### Documentation, logs, authorization
* **OpenAPI:** the endpoint is documented with 200, 400, 404 and 422, with the codes and the notice.
* **Logs:** the line of the call is written by `RequestLogFilter` (nothing to do). The four refusals are written at `WARN`
  by the advice: each new exception adds its branch to `refusalForLog` (`PLAN_NOT_FOUND, plan <code>`,
  `PLAN_RETIRED, plan <code>`, `AMOUNT_NOT_ALLOWED_FOR_PLAN, plan <code>`, `AMOUNT_TOO_SMALL_FOR_PLAN, plan <code>`). A quote
  that works writes nothing else: it decides nothing.
* **Authorization:** none. The service does not use `OperatorAuthorization`.

## Ports and layers

```
port QuoteLoan                            // IN
  in:  planCode: String, amount: Long, startDate: LocalDate?
  out: quote: LoanQuote

port FindPaymentPlanByCode                // OUT
  in:  code: String
  out: plan: PaymentPlan?                 // empty when no plan has it

object QuoteLoanService                   // @Service, @Transactional(readOnly)
  uses: FindPaymentPlanByCode, QuoteValidator, LoanScheduleCalculator, Clock
```

`QuoteLoanService` validates, finds the plan, checks it is not retired and the amount is within its limits, and calls
`LoanScheduleCalculator.quote`. `today` and the default start date come from `Instant.now(clock)` in UTC.

* **Repository:** `PaymentPlanRepository` also implements `FindPaymentPlanByCode`, with `findByCode(code)` in
  `PaymentPlanJpaRepository`. No migration: `code` already has a unique index.
* **Controller:** one controller for the endpoint, like the others: `QuoteLoanController`, with `QuoteQueryValidator` (reads
  the text of `QuoteQuery`), `QuoteAdapter`, and the objects of the answer above. The advice gets the branches for the
  four new exceptions, and `ViolationMessages` the new labels and `NOT_IN_THE_PAST`.

## Tests
Written with the code, layer by layer (`docs/TESTING.md`). Existing tests change only where a new sealed exception or a
new `FieldViolation.Code` makes them stop compiling, with your permission.
* **Calculator** (unit, no mocks, the heart): every example of the spec, and its limits: 1 installment, a plan with no
  interest, the last installment smaller and larger than the others, `$100.01` in 4, the half-up rounding of an installment
  and of an interest (a case that lands on exactly half a cent), 60 installments at the highest rate, `$0.06` in 4 (too
  small) and `$0.05` in 4 (not), February in a leap and a normal year, the 15-day rule with 14, 15 and 0 days left, December
  to January, the same inputs twice.
* **Validator, service** (mocks): each refusal and its order; the default start date from the clock; a retired plan; the
  amount at the plan's limits and one cent outside them.
* **Repository** (TestContainers): find by code, found, not found, other case, and with several plans.
* **Controller** (`@WebMvcTest`, service mocked): every row of the OUT table and of the 400 table, the body of the 200 with
  and without a notice, no header needed, a header ignored, the refusals written at `WARN`.
* **End to end:** the quote of the spec's examples 1 to 4 through real HTTP and MySQL, the notice, each refusal, a quote
  that leaves the tables untouched, and a caller who is not an operator.

## Decisions taken
* The calculation is a plain class in `domain/services`, not part of the models.
* The input problems come in the order of the spec (readable, then the rules of the values, then the plan), each group all
  at once, as `docs/ARCHITECTURE.md` says.
* `amount` and `startDate` are read as text and parsed by our validator, so all the unreadable ones are reported together.
* The answer has `notices`, with a code, `params` and a sentence, like the entries of `errors`.
* The lookup of the plan by code is case-insensitive, because its column is. The answer has the real code.
* `AMOUNT_NOT_ALLOWED_FOR_PLAN` has `params` (the limits in cents), a Problem Details extension only used there.
