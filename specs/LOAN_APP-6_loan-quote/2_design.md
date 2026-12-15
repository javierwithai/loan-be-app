# LOAN_APP-6: Design

How `1_spec.md` is reached and built (`docs/ARCHITECTURE.md`). `<root>` is the package
`com.javiermediavillavegas.loanapp`.

## MODELS

New, in `domain/model`. They are plain Kotlin: no framework, only JDK types and other models.

| Model | Fields | Notes |
|-------|--------|-------|
| `LoanQuote` | `amount: Long`, `planCode: String`, `frequency: PlanFrequency`, `aprBasisPoints: Int`, `startDate: LocalDate`, `installments: List<QuoteInstallment>`, `postponedFrom: LocalDate?` | `totalInterest` and `totalToPay` are computed: the sums over `installments`. `postponedFrom` is the due date the first installment would have had without the 15-day rule, or `null` if the rule did not apply (the notice of the spec). |
| `QuoteInstallment` | `number: Int`, `dueDate: LocalDate`, `principal: Long`, `interest: Long` | `total` is computed: `principal + interest`. The money is in cents. |

Existing models change nothing. `PaymentPlan` is read, not modified.

### The calculation (`LoanScheduleCalculator.quote(plan, amount, startDate): LoanQuote`)
A plain class in `domain/services`, with no dependencies and no state, injected into the service. It does rules 4 to 10 of
the spec. All decimal arithmetic is `BigDecimal` with `MathContext.DECIMAL128` (34 significant digits). Every rounding to cents is
`RoundingMode.HALF_UP`.

1. **Rate per period** `r = aprBasisPoints / 10000 / 26` for `BIWEEKLY`, `/ 12` for `MONTHLY`.
2. **Installment amount** `payment`: `round(amount / n)` if `r` is 0, otherwise `round(amount × r / (1 − (1 + r)^−n))`.
3. **Due dates**
   * `BIWEEKLY`: `startDate + 14 × k days`, for `k = 1..n`.
   * `MONTHLY`: let `last` be the last day of the start date's month. If `last − startDate ≥ 15` days, the first date is
     `last`, otherwise it is the last day of the next month, and `postponedFrom = last`. Each next date is the last day of
     the following month (`java.time.YearMonth.atEndOfMonth()`).
4. **For each installment `k = 1..n`**, with `balance` the principal still unpaid (it starts as `amount`):
   `interest = round(balance × r)`; `principal = payment − interest`, but for `k = n` it is `balance`; then
   `balance = balance − principal`.
5. **Too small** (rule 10): if any `principal` is 0 or less, the calculator throws `AmountTooSmallForPlanException`.

It does not look at the plan's limits or status: the service does (below).

### Other additions to the domain
* **`ViolationRule`** gets `NOT_IN_THE_PAST` (the value is a date before today).
* **Exceptions** (`domain/exception`, all `DomainException`, so the advice has to answer them):

  | Exception | Data | Thrown when |
  |-----------|------|-------------|
  | `PaymentPlanCodeNotFoundException` | `code` | No plan has that code. |
  | `PaymentPlanRetiredException` | `code` | The plan exists but is retired. |
  | `AmountNotAllowedForPlanException` | `code`, `minAmount`, `maxAmount` | The amount is outside the plan's limits. |
  | `AmountTooSmallForPlanException` | `code` | An installment would pay 0 or less. |

* **`QuoteValidator`** (`domain/validators`): `validate(amount: Long, startDate: LocalDate?, today: LocalDate)`: `amount`
  greater than 0 (`NOT_GREATER_THAN`, `limit: 0`), `startDate` not before `today` (`NOT_IN_THE_PAST`). All problems at once.

## API

### ENDPOINT
```
GET /loan-app/v1/quotes?amount=<cents>&plan=<plan code>&startDate=<yyyy-mm-dd>
```

| Parameter | Type | Required | Notes |
|-----------|------|----------|-------|
| `amount` | integer, in cents | yes | The purchase. |
| `plan` | text | yes | The code of the plan. The lookup is case-insensitive, because the code column is (`pay_in_4` finds `PAY_IN_4`); the answer has the real code. |
| `startDate` | date, `yyyy-mm-dd` | no | Defaults to today (UTC, from the injected `Clock`). |

* **Body:** none.
* **Headers:** none. The endpoint is public (rule 13 of the spec): no `Requesting-User-Id`, and any value of it is ignored
  (it is only written in the log line of the call).
* **Content type of the answer:** `application/json`, or `application/problem+json` for an error.

### OUT

| Status | Name | When | Body |
|--------|------|------|------|
| 200 | Success | The schedule could be calculated. | The quote, below. |
| 400 | Validation failed (`VALIDATION_FAILED`) | `amount` or `plan` is missing, `amount` is not a number, `startDate` is not a date, `amount` is not greater than 0, or `startDate` is in the past. | Problem Details with `errors`, as in `docs/ARCHITECTURE.md` (ERRORS): see below. |
| 404 | Not found (`PLAN_NOT_FOUND`) | No plan has that code. | Problem Details. `detail`: "We could not find that payment plan." |
| 422 | Plan retired (`PLAN_RETIRED`) | The plan is retired. | Problem Details. `detail`: "This plan is not offered any more." |
| 422 | Amount not allowed (`AMOUNT_NOT_ALLOWED_FOR_PLAN`) | The amount is below the plan's minimum or above its maximum. | Problem Details. `detail`: "This plan accepts purchases from $50.00 to $1,000.00." (the plan's limits), and `params`: `{ "minAmount": 5000, "maxAmount": 100000 }`. |
| 422 | Too small (`AMOUNT_TOO_SMALL_FOR_PLAN`) | An installment would pay 0 or less of the purchase. | Problem Details. `detail`: "The purchase is too small to split with this plan." |

The new `ProblemCode` values are `PLAN_RETIRED` (422), `AMOUNT_NOT_ALLOWED_FOR_PLAN` (422) and `AMOUNT_TOO_SMALL_FOR_PLAN` (422).
Only `AMOUNT_NOT_ALLOWED_FOR_PLAN` has `params`: a Problem Details extension, next to `code`, with the limits in cents so
the webapp can word the error itself.

**200 body** (money in cents, dates `yyyy-mm-dd`):
```json
{
  "amount": 10000,
  "plan": "PAY_IN_4",
  "frequency": "BIWEEKLY",
  "aprBasisPoints": 0,
  "startDate": "2026-12-15",
  "installments": [
    { "number": 1, "dueDate": "2026-12-29", "principal": 2500, "interest": 0, "total": 2500 },
    { "number": 2, "dueDate": "2027-01-12", "principal": 2500, "interest": 0, "total": 2500 }
  ],
  "totalInterest": 0,
  "totalToPay": 10000,
  "notices": []
}
```
`notices` is always there, empty when there is nothing to say. Each notice is `{ "code", "params", "message" }`, like an
entry of `errors`. Today there is one:
```json
{ "code": "FIRST_INSTALLMENT_POSTPONED",
  "params": { "dueDate": "2026-04-30", "postponedFrom": "2026-03-31" },
  "message": "Your first payment is due on April 30, 2026 and not on March 31, 2026, because fewer than 15 days are left in March." }
```
The sentence is written in the controller (it is presentation, like the messages of `errors`): the month is the one of the
start date. `params` are the dates, so the webapp can write its own.

**400 body**: the `errors` of `docs/ARCHITECTURE.md` (ERRORS), with the sentences of the spec:

| `field` | `code` | When |
|---------|--------|------|
| `amount` | `REQUIRED` / `NOT_A_NUMBER` / `NOT_GREATER_THAN` (`params`: `{ "limit": 0 }`) | missing / not a number / 0 or less |
| `plan` | `REQUIRED` | missing |
| `startDate` | `INVALID` / `NOT_IN_THE_PAST` | not a date / before today |

New labels for `ViolationMessages`: `plan` is "payment plan" and `startDate` is "start date". `NOT_IN_THE_PAST` reads
"The start date cannot be in the past.", and the amount of an error that uses the `amount` field keeps "purchase amount".

### Order of the checks
The three groups of the spec, each reported all at once, in this order (`docs/ARCHITECTURE.md`: the controller's problems
come before the domain's).
1. The controller reads `amount`, `plan` and `startDate` as text and reports what is missing, what is not a number and
   what is not a date. (They are text so that Spring does not stop at the first wrong one.)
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

### Domain
| | Name | Input | Output |
|-|------|-------|--------|
| IN | `QuoteLoan` | `planCode: String`, `amount: Long`, `startDate: LocalDate?` | `quote: LoanQuote` |
| OUT | `FindPaymentPlanByCode` | `code: String` | `plan: PaymentPlan?` |

`QuoteLoanService(findPaymentPlanByCode, quoteValidator, loanScheduleCalculator, clock)`: `@Service`, `@Transactional(readOnly = true)`. It
validates, finds the plan, checks it is not retired and the amount is within its limits, and calls
`LoanScheduleCalculator.quote`. `today` and the default start date come from `Instant.now(clock)` in UTC.

### Repository
`PaymentPlanRepository` also implements `FindPaymentPlanByCode`, with `findByCode(code)` in `PaymentPlanJpaRepository`. No
migration: `code` already has a unique index.

### Controller
One controller for the endpoint, as the other ones: `QuoteLoanController`, with `QuoteQueryValidator`, `QuoteAdapter`
and the DTOs `QuoteResponse`, `QuoteInstallmentResponse` and `NoticeResponse`. The advice gets the branches for the four
new exceptions, and `ViolationMessages` the new labels and `NOT_IN_THE_PAST`.

## Tests
Written with the code, layer by layer (`docs/TESTING.md`). Existing tests change only where a new sealed exception or a
new `FieldViolation.Code` makes them stop compiling, with your permission.
* **Calculator** (unit, no mocks, the heart): every example of the spec, and its limits: 1 installment, a plan with no interest, the
  last installment smaller and larger than the others, `$100.01` in 4, the half-up rounding of an installment and of an
  interest (a case that lands on exactly half a cent), 60 installments at the highest rate, `$0.06` in 4 (too small) and
  `$0.05` in 4 (not), February in a leap and a normal year, the 15-day rule with 14, 15 and 0 days left, December to
  January, the same inputs twice.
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
