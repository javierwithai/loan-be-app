# LOAN_APP-2: Design

How `1_spec.md` is built, layer by layer (`docs/ARCHITECTURE.md`). Names are in English and in Kotlin. `<root>` is the
package `com.javiermediavillavegas.loanapp`.

## Domain

### Models and types (`domain/model`)
* `PlanFrequency`: enum `BIWEEKLY`, `MONTHLY`.
* `PlanStatus`: enum `ACTIVE`, `RETIRED`.
* `PaymentPlan`: data class with `id: Long`, `code`, `name`, `installments: Int`, `frequency`, `aprBasisPoints: Int`,
  `minAmount: Long`, `maxAmount: Long`, `status`, `createdAt: Instant`. A model is only created with valid values.
  * `retire(): PaymentPlan` returns a copy with status `RETIRED`. If it is already retired it throws
    `PaymentPlanAlreadyRetiredException`.
  * `accepts(amount: Long): Boolean` is `minAmount <= amount <= maxAmount`.

### Exceptions (`domain/exception`)
They carry business data and no HTTP information.

| Exception | Data | Thrown when |
|-----------|------|-------------|
| `ValidationFailedException` | `violations: List<DomainViolation>` (`property`, `message`) | Values break a rule. Never empty. |
| `ForbiddenException` | | The caller is not an operator. |
| `PaymentPlanNotFoundException` | `planId` | No plan has that id. |
| `PaymentPlanCodeAlreadyExistsException` | `code` | The code is taken. |
| `PaymentPlanAlreadyRetiredException` | `planId` | The plan is already retired. |

### Validators (`domain/validators`)
* `PaymentPlanValidator.validate(values: PaymentPlanValues)`: one validator for the model; the frequency is an enum, so
  it needs no check. It collects every problem and throws one `ValidationFailedException`. Rules and messages:

  | Property | Rule | Message |
  |----------|------|---------|
  | `code` | 1 to 40 characters, `[A-Z][A-Z0-9_]*` | `Only capital letters, digits and _, starting with a letter.` (at most 40 characters: `Must have at most 40 characters.`) |
  | `name` | not blank, at most 100 characters | `Must not be blank.` / `Must have at most 100 characters.` |
  | `installments` | 1 to 60 | `Must be between 1 and 60.` |
  | `aprBasisPoints` | 0 to 3600 (so never negative) | `Must be between 0 and 3600.` |
  | `minAmount` | greater than 0 | `Must be greater than 0.` |
  | `maxAmount` | greater than `minAmount` (only checked when `minAmount` is valid, so one mistake is not reported twice) | `Must be greater than minAmount.` |

* `PaymentPlanFilterValidator.validate(amount)`: `amount`, when present, greater than 0: `Must be greater than 0.`

### Authorization (`domain/authorization`)
* `OperatorAuthorization(operatorIds: Set<Long>)`, a plain class with `requireOperator(operatorId: Long?)`. It throws
  `ForbiddenException` when the id is `null` or not in the set. It is created in `configuration` because the ids come
  from properties, which the domain does not read.

### Ports (`domain/services/inports`, `outports`)
Each port is an interface with one method, one input object and one output object defined inside it.

| IN port | Input | Output |
|---------|-------|--------|
| `CreatePaymentPlan` | `requestingOperatorId: Long`, `code`, `name`, `installments`, `frequency`, `aprBasisPoints`, `minAmount`, `maxAmount` | `plan: PaymentPlan` |
| `GetPaymentPlan` | `planId: Long` | `plan: PaymentPlan` |
| `ListPaymentPlans` | `requestingOperatorId: Long?`, `includeRetired: Boolean`, `amount: Long?` | `plans: List<PaymentPlan>` |
| `RetirePaymentPlan` | `requestingOperatorId: Long`, `planId: Long` | `plan: PaymentPlan` |

| OUT port | Input | Output |
|----------|-------|--------|
| `SavePaymentPlan` | the values of a new plan and `createdAt` (status is always `ACTIVE`) | `plan: PaymentPlan` (with its id). Throws `PaymentPlanCodeAlreadyExistsException`. |
| `FindPaymentPlan` | `planId` | `plan: PaymentPlan?` |
| `FindPaymentPlans` | `statuses: Set<PlanStatus>` | `plans: List<PaymentPlan>`, ordered by `code` |
| `MarkPaymentPlanRetired` | `planId` | `retired: Boolean`: `false` if it was not `ACTIVE` anymore (someone else retired it) |

### Services (`domain/services`)
One `@Service` per use case, each `@Transactional` (read-only for the two reads) and each with only the dependencies it
needs. (An earlier version of this design had one `PaymentPlanService` for the four; its constructor grew to eight
dependencies, so it was split.)
* **`CreatePaymentPlanService(savePaymentPlan, operatorAuthorization, paymentPlanValidator, clock)`:** `requireOperator`,
  validate, then `SavePaymentPlan` with `createdAt = Instant.now(clock)`.
* **`GetPaymentPlanService(findPaymentPlan)`:** `FindPaymentPlan`, or `PaymentPlanNotFoundException`.
* **`ListPaymentPlansService(findPaymentPlans, operatorAuthorization, paymentPlanFilterValidator)`:** if `includeRetired`,
  `requireOperator`; validate the filter (the operator is checked first, so a caller who may not ask learns nothing
  about our validation); `FindPaymentPlans` with `{ACTIVE}` or `{ACTIVE, RETIRED}`; keep the ones that `accepts(amount)`
  when there is an amount. (The filter is applied here, not in SQL, so the rule lives in one place and there are few
  plans.)
* **`RetirePaymentPlanService(findPaymentPlan, markPaymentPlanRetired, operatorAuthorization)`:** `requireOperator`; find
  the plan or `PaymentPlanNotFoundException`; `plan.retire()` (throws if already retired); `MarkPaymentPlanRetired`, and
  if it answers `false` (another request retired it in between) throw `PaymentPlanAlreadyRetiredException`; answer the
  retired plan.

## Repository (`repository/paymentplan`)
* **Migration `V2__create_payment_plan.sql`:**
  ```sql
  CREATE TABLE payment_plan (
      id                BIGINT       NOT NULL AUTO_INCREMENT,
      code              VARCHAR(40)  CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
      name              VARCHAR(100) NOT NULL,
      installments      INT          NOT NULL,
      frequency         VARCHAR(16)  NOT NULL,
      apr_basis_points  INT          NOT NULL,
      min_amount        BIGINT       NOT NULL,
      max_amount        BIGINT       NOT NULL,
      status            VARCHAR(16)  NOT NULL,
      created_at        DATETIME     NOT NULL,
      PRIMARY KEY (id),
      CONSTRAINT uk_payment_plan_code UNIQUE (code),
      CONSTRAINT ck_payment_plan_installments CHECK (installments BETWEEN 1 AND 60),
      CONSTRAINT ck_payment_plan_apr CHECK (apr_basis_points BETWEEN 0 AND 3600),
      CONSTRAINT ck_payment_plan_amounts CHECK (min_amount > 0 AND max_amount > min_amount),
      CONSTRAINT ck_payment_plan_frequency CHECK (frequency IN ('BIWEEKLY', 'MONTHLY')),
      CONSTRAINT ck_payment_plan_status CHECK (status IN ('ACTIVE', 'RETIRED'))
  );
  ```
  `ascii_general_ci` makes `code` case-insensitive: the canonical form is capitals (the domain only accepts those), and
  the table never lets `pay_in_4` live next to `PAY_IN_4`. The CHECKs repeat the domain rules: a second defence, so no
  bug or manual change can store a negative rate. `created_at` is in whole seconds.
* **`entity/PaymentPlanEntity`:** the JPA class for the table (a normal class with `var` properties and no constructor
  parameters, enums as strings, `createdAt` as `Instant`). It never leaves the repository. Hibernate stores instants in
  UTC by itself (a test checks it), so no time zone property is needed.
* **`PaymentPlanJpaRepository`:** Spring Data interface with `findByStatusInOrderByCodeAsc(statuses)` and, added in
  task 12, a `@Modifying` query `update ... set status = 'RETIRED' where id = :id and status = 'ACTIVE'` that returns the
  number of rows changed.
* **`adapter/PaymentPlanEntityAdapter`:** entity to model and new-plan values to entity. The creation date is cut to whole
  seconds (not rounded up), as the column keeps them, so what is saved is what is read back.
* **`PaymentPlanRepository`:** `@Repository` implementing the four OUT ports. `save` does `saveAndFlush`; if the database
  answers a duplicate key on `uk_payment_plan_code` it throws `PaymentPlanCodeAlreadyExistsException` (any other integrity
  error is not translated). `MarkPaymentPlanRetired` answers `rows == 1`.

## Controller

### Endpoints (one controller per endpoint, all under `/v1/payment-plans`)
One controller per use case, as with the services: `CreatePaymentPlanController`, `GetPaymentPlanController`,
`ListPaymentPlansController` and `RetirePaymentPlanController`. A single controller had eight dependencies, and every new
endpoint changed the tests of the others. They share the path and the documentation tag.

| Method and path | Header | Body or query | Success |
|-----------------|--------|---------------|---------|
| `POST /` | `Requesting-Operator-Id` | `CreatePaymentPlanRequest` | 201, `PaymentPlanResponse`, `Location` |
| `GET /{planId}` | none | | 200, `PaymentPlanResponse` |
| `GET /` | `Requesting-Operator-Id` only with `status=ALL` | `amount`, `status` | 200, `List<PaymentPlanResponse>` |
| `PATCH /{planId}` | `Requesting-Operator-Id` | `RetirePaymentPlanRequest` | 200, `PaymentPlanResponse` |

* `Location` is relative and built from the context path: `/loan-app/v1/payment-plans/{id}`.
* The header is read as a `Long`, so a missing or non-numeric one is answered by the existing advice (`REQUIRED` /
  `INVALID` "Must be a number."). For `GET /` it is optional, and the validator below asks for it when `status=ALL`.

### DTOs, validators, adapter
* **`dto/CreatePaymentPlanRequest`:** every field nullable (`code`, `name`, `installments`, `frequency`, `aprBasisPoints`,
  `minAmount`, `maxAmount`), so a missing field can be told apart. `frequency` is an enum of the DTO
  (`BIWEEKLY`, `MONTHLY`), so an unknown value is already an `INVALID` on `frequency` from the advice. Numbers sent
  for an enum are rejected (`spring.jackson.deserialization.fail-on-numbers-for-enums=true`, if it is not set yet).
* **`dto/RetirePaymentPlanRequest`:** `status: String?`.
* **`dto/PaymentPlanResponse`:** the fields of the spec, with `frequency` and `status` as strings.
* **`validator/CreatePaymentPlanRequestValidator`:** every missing field is `REQUIRED` "Field is required.", all at once,
  as one `ValidationException`. The domain checks the values afterwards.
* **`validator/RetirePaymentPlanRequestValidator`:** `status` missing is `REQUIRED`; anything but `RETIRED` is `INVALID`
  "Must be RETIRED.". This is a rule about what the request can mean (it only supports retiring), not about a plan's value.
* **`validator/ListPaymentPlansQueryValidator`:** `status` can only be `ACTIVE` or `ALL` (`INVALID` "Must be ACTIVE or
  ALL."); with `ALL`, the `Requesting-Operator-Id` header is required (`REQUIRED` "Header is required."). It receives the
  `status` as text on purpose, so the message above is ours and not Spring's generic one.
* **`adapter/PaymentPlanAdapter`:** request to IN port input, and model to `PaymentPlanResponse`.

### Errors (`ProblemCode` and `ApiExceptionHandler`)
* New `ProblemCode` values: `FORBIDDEN` (403), `PLAN_NOT_FOUND` (404), `PLAN_CODE_ALREADY_EXISTS` (409),
  `PLAN_ALREADY_RETIRED` (409).
* One new handler in the advice, for `DomainException`, the sealed base of the five exceptions (so the handler must deal with
  every one of them, and the advice stays under detekt's limit of functions per class). It builds the detail from the
  exception's data:

  | Exception | Code | Detail |
  |-----------|------|--------|
  | `ValidationFailedException` | `VALIDATION_FAILED` | The same body as the controller's validators: an `errors` list, `INVALID` for each violation, `field` = the domain property (it is the same name the client sends, so no translation is needed yet). |
  | `ForbiddenException` | `FORBIDDEN` | `The requesting user is not allowed to perform this operation.` |
  | `PaymentPlanNotFoundException` | `PLAN_NOT_FOUND` | `Payment plan 99 does not exist.` |
  | `PaymentPlanCodeAlreadyExistsException` | `PLAN_CODE_ALREADY_EXISTS` | `A payment plan with code PAY_IN_4 already exists.` |
  | `PaymentPlanAlreadyRetiredException` | `PLAN_ALREADY_RETIRED` | `Payment plan 1 is already retired.` |

### Documentation
OpenAPI annotations only in the controller and its DTOs: `@Tag`, an `@Operation` per endpoint, an `@ApiResponse` for
each status it can answer (the table above plus 400), `Requesting-Operator-Id` documented as a header, and examples of
the plan.

## Configuration
* `AuthorizationProperties` (`app.authorization`): `operatorIds: Set<Long>`, empty by default.
* `AuthorizationConfiguration`: the `@Bean` that builds `OperatorAuthorization` from it.
* `application-local.properties`: `app.authorization.operator-ids=1`. `application-prod.properties`: a comment saying the
  environment provides it. `application.properties`: the Hibernate time zone above.

## Demo data
`scripts/load-example-plans.sh` calls `POST /v1/payment-plans` as operator 1 for the four example plans, against
`http://localhost:8080/loan-app` (or the URL given as an argument), and says which already existed (409). The README
documents it.

## Tests
Each layer has its own, written with the code (`docs/TESTING.md`). Existing tests do not change.
* **Domain** (no Spring, mocked ports): the validators (every rule, its limits 0, 1, 60, 61, 3600, 3601, -1, and several
  problems at once), the model (`retire`, `accepts` at the limits), `OperatorAuthorization`, and the service (each use
  case: authorization, validation order, the retire race answered `false`, the filter with and without amount, active only
  or both statuses).
* **Repository** (TestContainers MySQL, with the limit cases of `docs/TESTING.md`): save and read back; duplicate code;
  two threads saving the same code (one wins, one gets the exception); the CHECKs reject what the domain would
  (negative rate, `max <= min`) when written directly; find by statuses with an empty table, one plan, several plans of
  both statuses, and order by `code`; the conditional update on an active plan, on a retired one and on an unknown id.
* **Controller** (`@WebMvcTest`, IN ports mocked): every example of the spec's sections Creating, Reading and Retiring:
  status, headers (`Location`) and body; the header cases; missing, wrong-type and unknown values; `status` and `amount`
  query cases; a domain exception from a mocked port for each new handler.
* **ArchUnit:** the architecture tests still pass with the new classes.
* **End to end** (one per use case, happy path and the main error): create and read it back; list with the amount filter
  and with `status=ALL`; retire and see it gone from the list; non-operator gets 403; duplicate code gets 409; two requests
  creating the same code at the same time (one 201, one 409).

## Decisions that need your approval
1. **One service per use case** (decided while building task 7; it replaces the "one service for the four use cases" this
   design started with). `PaymentPlanService` had eight dependencies by the last task, and each use case needs two to four.
2. **The amount filter in the service, not in SQL.** It keeps the rule (`accepts`) in one place. It is fine while plans are
   few (dozens). If they grow, it moves to the query.
3. **Two request rules live in the controller:** the PATCH only accepts `RETIRED`, and `status` in the list can only be
   `ACTIVE` or `ALL`. They are about what the API accepts, not about a plan, and the domain would otherwise need a
   "status change" concept it does not have. Everything about a plan's values is in the domain.
4. **Database CHECK constraints** repeat the domain rules. It is deliberate duplication as a last defence. The downside is
   that a change to a limit (say, 60 installments) needs a new migration too.
5. **Relative `Location`** (`/loan-app/v1/payment-plans/1`), as in the spec's example, instead of the absolute URL
   Spring builds by default.
