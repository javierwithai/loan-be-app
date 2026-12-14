Ticket state: IN_PROGRESS

# LOAN_APP-2: Payment plans

Type: feature, backend ticket. It is feature 1 of `specs/ROADMAP.md`.

## What it does
Payment plans are the options a customer can choose to split a purchase: how many installments, how often, and at what
interest. They live in the database and an operator manages them through the API (the webapp project will have a screen
for it), so a new plan needs no release.

This is the first ticket with data and endpoints of its own. It also builds the check that a caller is an operator, which
later tickets reuse.

## Requirements

### The plan
1. A plan has:

   | Field | Meaning |
   |-------|---------|
   | `id` | Number assigned by the service. |
   | `code` | Unique, e.g. `PAY_IN_4`. What other features and clients use to refer to a plan. |
   | `name` | What the customer sees, e.g. "Pay in 4". |
   | `installments` | How many payments. |
   | `frequency` | `BIWEEKLY` (every 2 weeks) or `MONTHLY`. |
   | `aprBasisPoints` | Annual interest rate in basis points: 1500 is 15.00%, and 0 means no interest. (The roadmap calls it `apr`.) |
   | `minAmount`, `maxAmount` | The purchase amounts the plan accepts, in cents, both included. |
   | `status` | `ACTIVE` or `RETIRED`. |
   | `createdAt` | When it was created (UTC). |

2. Values (checked by the domain, which reports every problem at once):
   * `code`: 1 to 40 characters; capital letters, digits and `_`; it starts with a letter.
   * `name`: not blank, at most 100 characters.
   * `installments`: from 1 to 60 (the upper limit is proposed).
   * `frequency`: one of the two values above.
   * `aprBasisPoints`: from 0 to 3600 (0% to 36%). It cannot be negative.
   * `minAmount`: greater than 0. `maxAmount`: greater than `minAmount`.
3. `code` is unique among all plans, retired ones included, also when two requests create the same code at the same time:
   one succeeds and the other gets 409, never a 500.
4. A plan is never deleted, and its terms are never edited, because loans made later will keep them. The only change
   allowed is to retire it. To change anything else, an operator retires the plan and creates another.

### Operators
5. An operator is a user. The operations marked "operator" below need the `Requesting-User-Id` header, a number, set by
   the gateway (`docs/ARCHITECTURE.md`, AUTHORIZATION), and the user must be an operator.
   * Missing, or not a number: 400 `VALIDATION_FAILED`.
   * A valid number that is not an operator: 403 `FORBIDDEN`.
6. Who is an operator: the ids listed in the application properties (`app.authorization.operator-ids`). The local profile
   lists one operator, with id 1.

### Endpoints (all under the context path and `/v1`)
7. `POST /v1/payment-plans` (operator) creates a plan from `code`, `name`, `installments`, `frequency`,
   `aprBasisPoints`, `minAmount` and `maxAmount`. Answers 201 with the plan in the body, status `ACTIVE`, and a
   `Location` header pointing to it.
8. `GET /v1/payment-plans/{planId}` returns one plan, active or retired. It needs no identity header: plans are public
   data.
9. `GET /v1/payment-plans` returns the `ACTIVE` plans, ordered by `code`. It is not paged (there are few plans).
   * `?amount=<cents>` keeps only the plans that accept that amount (`minAmount` <= amount <= `maxAmount`). It must be an
     integer greater than 0.
   * `?status=ALL` (operator) returns the retired ones as well. Without being an operator, it is 403. `status` can only
     be `ACTIVE` or `ALL`.
   * Both can be used together.
10. `PATCH /v1/payment-plans/{planId}` (operator) with the body `{ "status": "RETIRED" }` retires the plan and answers 200
    with it. `status` is required and `RETIRED` is the only value accepted (a plan is never made active again). A plan
    already retired is rejected. Retiring a plan changes nothing else (the loans that exist are not touched, there are
    none yet).

### Errors
11. New error codes, in the Problem Details format of `docs/ARCHITECTURE.md`:

    | Code | Status | When |
    |------|--------|------|
    | `VALIDATION_FAILED` | 400 | Invalid values of a plan, a missing or invalid header, a wrong `amount` or `status` parameter, a path id that is not a number. All problems at once. |
    | `FORBIDDEN` | 403 | The caller is not an operator. |
    | `PLAN_NOT_FOUND` | 404 | No plan has that id. |
    | `PLAN_CODE_ALREADY_EXISTS` | 409 | Creating a plan with a code already used. |
    | `PLAN_ALREADY_RETIRED` | 409 | Retiring a retired plan. |

### Data and demo
12. A database migration creates the plans table. The `code` is unique at the database level, so the rule of requirement 3
    holds whatever happens at the same time.
13. The four example plans of the roadmap (`PAY_IN_4`, `MONTHS_3`, `MONTHS_6`, `MONTHS_12`) can be loaded into a running
    local service with one command: a script that calls the API as operator 1. It is not a migration: tests also
    run with the local profile, so a migration would put plans into their database. The README says how to run it.

### Documentation
14. The endpoints are documented in the OpenAPI spec, with every response each one can give (`docs/ARCHITECTURE.md`,
    DOCUMENTATION).

## Out of scope
* Editing or deleting a plan, plans per merchant, promotional rates.
* Calculating a schedule or a quote from a plan (the next ticket, feature 3).
* Customers, merchants, and anything that uses a plan.
* Idempotency keys (feature 5). Creating twice with the same `code` is already prevented by requirement 3.
* A screen to manage plans (the webapp project).

## Examples
Paths are shown without the context path (`/loan-app` locally). Amounts are in cents. `createdAt` comes from the clock.
Messages in `errors` are for humans and may change.

The plan used in the examples is `PAY_IN_4` (id 1): `{ "id": 1, "code": "PAY_IN_4", "name": "Pay in 4", "installments": 4,
"frequency": "BIWEEKLY", "aprBasisPoints": 0, "minAmount": 5000, "maxAmount": 100000, "status": "ACTIVE",
"createdAt": "2026-12-14T10:15:30Z" }`.

### Creating
1. **An operator creates a plan.**

   `POST /v1/payment-plans` with `Requesting-User-Id: 1`:
   ```json
   { "code": "PAY_IN_4", "name": "Pay in 4", "installments": 4, "frequency": "BIWEEKLY",
     "aprBasisPoints": 0, "minAmount": 5000, "maxAmount": 100000 }
   ```
   Response: `201`, header `Location: /loan-app/v1/payment-plans/1`, and the plan above as the body.

2. **Invalid values: all problems at once.**

   `POST /v1/payment-plans` with `Requesting-User-Id: 1`:
   ```json
   { "code": "pay in 4", "name": "  ", "installments": 0, "frequency": "BIWEEKLY",
     "aprBasisPoints": 4000, "minAmount": 5000, "maxAmount": 5000 }
   ```
   Response: `400`, `application/problem+json`:
   ```json
   { "title": "Bad Request", "status": 400, "detail": "The request has 5 invalid fields.", "code": "VALIDATION_FAILED",
     "errors": [
       { "field": "code", "code": "INVALID", "message": "Only capital letters, digits and _, starting with a letter." },
       { "field": "name", "code": "INVALID", "message": "Must not be blank." },
       { "field": "installments", "code": "INVALID", "message": "Must be between 1 and 60." },
       { "field": "aprBasisPoints", "code": "INVALID", "message": "Must be between 0 and 3600." },
       { "field": "maxAmount", "code": "INVALID", "message": "Must be greater than minAmount." } ] }
   ```

   A negative rate is also invalid: `"aprBasisPoints": -100` gives `{ "field": "aprBasisPoints", "code": "INVALID",
   "message": "Must be between 0 and 3600." }`.

3. **Fields missing or of the wrong type.**
   * A body without `installments`: `400`, `{ "field": "installments", "code": "REQUIRED", "message": "Field is required." }`
     (the controller checks that the fields are present, before the domain checks their values).
   * `"installments": "four"`: `400`, `{ "field": "installments", "code": "INVALID", "message": "Has an invalid value." }`.
   * `"frequency": "WEEKLY"`: `400`, `{ "field": "frequency", "code": "INVALID", "message": "Has an invalid value." }`.
   * No body: `400`, `{ "field": "<body>", "code": "REQUIRED", "message": "Request body is required." }`.

4. **The `Requesting-User-Id` header.**
   * Missing: `400`, `{ "field": "Requesting-User-Id", "code": "REQUIRED", "message": "Header is required." }`.
   * `Requesting-User-Id: abc`: `400`, `{ "field": "Requesting-User-Id", "code": "INVALID", "message": "Must be a number." }`.
   * `Requesting-User-Id: 7` (not in the list of operators): `403`:
     ```json
     { "title": "Forbidden", "status": 403, "detail": "The requesting user is not allowed to perform this operation.",
       "code": "FORBIDDEN" }
     ```
     Nothing is saved.

5. **A code already used** (also a retired plan's, also two requests at the same time: one gets 201 and the other this).

   `POST /v1/payment-plans` with the body of example 1 when `PAY_IN_4` exists: `409`:
   ```json
   { "title": "Conflict", "status": 409, "detail": "A payment plan with code PAY_IN_4 already exists.",
     "code": "PLAN_CODE_ALREADY_EXISTS" }
   ```

### Reading
6. **One plan.** `GET /v1/payment-plans/1`, no identity header: `200` with the plan.
   A retired plan is also returned, with `"status": "RETIRED"`.
   * `GET /v1/payment-plans/99` (it does not exist): `404`, code `PLAN_NOT_FOUND`, detail `Payment plan 99 does not exist.`
   * `GET /v1/payment-plans/abc`: `400`, `{ "field": "planId", "code": "INVALID", "message": "Must be a number." }`.

7. **The active plans.** With the four example plans (`PAY_IN_4`, `MONTHS_3`, `MONTHS_6`, `MONTHS_12`) created:

   `GET /v1/payment-plans`: `200`, a JSON array with the four, ordered by `code`: `MONTHS_12`, `MONTHS_3`, `MONTHS_6`,
   `PAY_IN_4` (alphabetical order).

   With no plans created: `200` and `[]`.

8. **Filtering by amount** (the example plans accept: `PAY_IN_4` 5000 to 100000, `MONTHS_3` 10000 to 200000, `MONTHS_6`
   20000 to 500000, `MONTHS_12` 50000 to 1000000):

   | Request | Plans returned |
   |---------|----------------|
   | `?amount=15000` | `MONTHS_3`, `PAY_IN_4` |
   | `?amount=5000` (the minimum, included) | `PAY_IN_4` |
   | `?amount=100000` (the maximum of `PAY_IN_4`, included) | `MONTHS_12`, `MONTHS_3`, `MONTHS_6`, `PAY_IN_4` |
   | `?amount=100001` | `MONTHS_12`, `MONTHS_3`, `MONTHS_6` |
   | `?amount=4999` | none (`[]`) |
   | `?amount=0` | `400`, `{ "field": "amount", "code": "INVALID", "message": "Must be greater than 0." }` |
   | `?amount=abc` | `400`, `{ "field": "amount", "code": "INVALID", "message": "Must be a number." }` |

9. **Retired plans.** With `MONTHS_3` retired:
   * `GET /v1/payment-plans`: the other three (`MONTHS_3` is not listed).
   * `GET /v1/payment-plans?status=ALL` with `Requesting-User-Id: 1`: all four, `MONTHS_3` with `"status": "RETIRED"`.
   * `GET /v1/payment-plans?status=ALL&amount=15000` as operator 1: `MONTHS_3` (retired) and `PAY_IN_4`.
   * `?status=ALL` with no `Requesting-User-Id`: `400` (header required). With operator 7 (not an operator): `403`.
   * `?status=DONE`: `400`, `{ "field": "status", "code": "INVALID", "message": "Must be ACTIVE or ALL." }`.

### Retiring
10. **An operator retires a plan.** `PATCH /v1/payment-plans/1` with `Requesting-User-Id: 1` and the body
    `{ "status": "RETIRED" }`: `200` with the plan, now `"status": "RETIRED"`. Nothing else changes: its `code` stays
    taken (example 5).
    * Again: `409`, code `PLAN_ALREADY_RETIRED`, detail `Payment plan 1 is already retired.`
    * `PATCH /v1/payment-plans/99`: `404`, code `PLAN_NOT_FOUND`.
    * Body `{ "status": "ACTIVE" }`: `400`, `{ "field": "status", "code": "INVALID", "message": "Must be RETIRED." }`.
    * Body `{}`: `400`, `{ "field": "status", "code": "REQUIRED", "message": "Field is required." }`.
    * Operator 7: `403`, and the plan is not changed.
    * No header: `400` (header required).
