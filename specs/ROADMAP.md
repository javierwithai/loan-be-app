# Roadmap

Every feature the backend should have, with what each one does. It is a draft to read and fix: change, remove, add,
reorder. Nothing here is a ticket yet. When it is agreed, each feature (or a part of one) becomes a ticket in `specs/`
with its own `1_spec.md`, `2_design.md` and `3_tasks.md` (`docs/WAY_OF_WORKING.md`, TICKETS).

Numbers are stable: "3.2" means requirement 2 of feature 3. A feature depends on the ones listed in "Needs".

The product: a "pay over time" service. A customer buys from a merchant and pays in installments.
The price of the loan is known before accepting it, and there are no hidden fees. The webapp is another project; it
only uses this service's HTTP API.

**Where it is going:** a simple app in which a customer sees the plans available at checkout, picks one and creates a
loan, and, from their dashboard, picks a date and sees the state of the loan on that day. **No real money moves**: the
state is a simulation worked out from the loan's schedule and the date picked (a 12-month monthly loan shows its whole
calendar on day 1, and, on month 6, the payments up to then as done and the calendar of the rest). The features that
serve it are 1, 2, 3, 5, 6, 7 and 19; features 9 to 12 and 14 to 16 assume payments that really happen, and are to be
reviewed (see "Questions open" at the end).

## Rules for every feature
* **Money** is an amount in cents (an integer) in one currency, USD. There are no floating point numbers for money. A
  rounding rule is written in each feature that divides money.
* **Time** comes from the injected `Clock`, in UTC. Dates of installments are calendar dates (no time of day).
* **Who is calling:** this service does not authenticate. The gateway sends `Requesting-User-Id` (`docs/STACK.md`). A
  customer only sees and changes their own data. Merchants are identified by their own header (see 2). An operator is
  a user of our own team (for example, the one who creates the payment plans): the same `Requesting-User-Id`, and the
  service checks that the user is listed as an operator (see 1 and 16).
* **Errors** use Problem Details with our codes (`docs/ARCHITECTURE.md`, ERRORS). Each feature lists the ones it adds.
* **No fees on top:** the total a customer pays is the amount plus the interest of the plan, shown before accepting. There
  are no late fees, no prepayment penalties and no other charges.
* **Changes that must not be repeated** (creating a loan, paying, refunding) accept an `Idempotency-Key` header (see 5).

## Overview
| # | Feature | Needs |
|---|---------|-------|
| 1 | Payment plans | |
| 2 | Users and merchants | |
| 3 | Loan quote and schedule | 1 |
| 4 | Credit decision | 2, 3 |
| 5 | Idempotency | |
| 6 | Checkout sessions | 2, 3, 5 |
| 7 | Loans | 4, 5, 6 |
| 8 | Ledger (out for now: `specs/TODO.md`) | |
| 9 | Payments | 5, 7, 8 |
| 10 | Early payoff | 3, 9 |
| 11 | Refunds | 8, 9 |
| 12 | Automatic collection | 9 |
| 13 | Domain events (not in v1) | |
| 14 | Metrics and health | 7, 9, 12 |
| 15 | Loan history | 7, 9, 11 |
| 16 | Operations API | 7, 9, 12 |
| 17 | Container image and deployment (later) | |
| 18 | Plain-language loan explanation (later) | 7 |
| 19 | Loan state on a date (simulation) | 7 |

## Suggested order of tickets
Each step can be released on its own, and each only uses what is before it. The first round ends with the service being
usable from the webapp; the rest makes it robust.

| Step | Feature | Why here |
|------|---------|----------|
| 1 | 1 Payment plans | The first data and API of the service; it also builds the operator check. |
| 2 | 3 Loan quote and schedule | The core calculation, with no database: the best place to get the money rules right. |
| 3 | 2 Users and merchants | The two parties every later feature refers to. |
| 4 | 5 Idempotency | A foundation the next features use. |
| 5 | (8 Ledger) | Out for now: `specs/TODO.md`. |
| 6 | 6 Checkout sessions | How a purchase starts. |
| 7 | 4 Credit decision | Needed to accept a loan. |
| 8 | 7 Loans | The central feature. After it, a webapp can show checkout and the customer's loans. |
| 9 | 9 Payments | Money moves for the first time. |
| 10 | 12 Automatic collection | Needs payments and loans. |
| 11 | 14 Metrics and health | Measures what exists by now (loans, payments, the job). |
| 12 | 10 Early payoff | Builds on payments and the quote. |
| 13 | 11 Refunds | The most complex change to a live loan, so it goes when the base is solid. |
| 14 | 16 Operations API | What support needs. |
| 15 | 15 Loan history | Reads what loans, payments and refunds already store. |
| Later | 17, 18 | Not decided yet. |

---

## 1. Payment plans
The plans a customer can choose from. Plans live in the database and are managed through the API (the webapp project
will have a screen for it), so a new plan needs no release.

**Requirements**
1. A plan has: `id`, `code` (unique, e.g. `PAY_IN_4`), `name`, `installments` (count), `frequency` (`BIWEEKLY` or
   `MONTHLY`), `aprBasisPoints` (annual rate in basis points: 1500 is 15.00%, 0 means no interest, never negative), `minAmount` and
   `maxAmount` (in cents),
   `status` (`ACTIVE` or `RETIRED`) and `createdAt`.
2. `POST /v1/payment-plans` (an operator: the user of `Requesting-User-Id` must be one, see 16.1) creates a plan (201
   with `Location`). The domain validates it: at least 1
   installment, APR between 0% and 36%, min greater than 0 and lower than max, `code` made of capital letters, digits and
   `_`, name not blank.
3. `GET /v1/payment-plans/{planId}` reads one. `GET /v1/payment-plans` lists the `ACTIVE` ones (an operator can ask for
   all with `?status=ALL`).
4. `GET /v1/payment-plans?amount=...` returns only the active plans that accept that amount (min and max included).
5. A plan is never edited or deleted, because loans were made with its terms. To change one, an operator retires it
   (`PATCH /v1/payment-plans/{planId}` with `{ "status": "RETIRED" }`) and creates another. A retired plan cannot be chosen any more.
6. A loan keeps a copy of the terms it was made with (7.3), so nothing done to a plan affects existing loans.
7. Example plans for the demo and the local profile (loaded by `scripts/load-example-plans.sh`, which calls the API):

   | code | name | installments | frequency | APR | min | max |
   |------|------|--------------|-----------|-----|-----|-----|
   | PAY_IN_4 | Pay in 4 | 4 | BIWEEKLY | 0% | $50.00 | $1,000.00 |
   | MONTHS_3 | 3 months | 3 | MONTHLY | 0% | $100.00 | $2,000.00 |
   | MONTHS_6 | 6 months | 6 | MONTHLY | 15% | $200.00 | $5,000.00 |
   | MONTHS_12 | 12 months | 12 | MONTHLY | 30% | $500.00 | $10,000.00 |

**Out of scope:** plans per merchant, promotional rates, editing a plan.
**Errors:** `VALIDATION_FAILED`, `PLAN_CODE_ALREADY_EXISTS` (409), `PLAN_NOT_FOUND` (404), `PLAN_ALREADY_RETIRED` (409),
`FORBIDDEN` (403).

---

## 2. Users and merchants
The two kinds of parties. Kept small: only what the other features need. Built in `specs/LOAN_APP-7_customers-and-merchants`.

**Requirements**
1. We handle users. A user has: `id` (assigned by the login application, which keeps the password), `firstName`,
   `lastName`, `age` (18 to 120), `email` (unique, whatever its capitals), `creditLimit` (cents) and `createdAt`. For the
   time being, a customer is a user who is not an operator (`specs/IMPORTANT_NOTES.md`).
2. `POST /v1/users` registers a user, with the id in the body and no user header: it is open, and must be reachable only
   by the login application. The credit limit is a default from the properties ($1,500.00). Returns 201 with `Location`.
3. `GET /v1/users/{userId}` returns it. Only that user can read it, an operator included (an operator seeing other users'
   data is in `specs/TODO.md`).
4. A merchant has: `id`, `name`, `createdAt`. Merchants are not users and cannot register themselves.
   `POST /v1/merchants` creates one (an operator does it, see 16) and `GET /v1/merchants/{merchantId}` reads it (an
   operator too).
5. Merchant calls (6, 11) come with the `Requesting-Merchant-Id` header, which the gateway sets.
6. Validation (in the domain): names not blank and at most 100 characters, with no emojis; email with a valid shape, at
   most 254 characters and no emojis.

**Out of scope:** passwords, profiles, addresses, identity checks, deleting or updating users.
**Errors:** `VALIDATION_FAILED`, `USER_ALREADY_REGISTERED` (409), `EMAIL_ALREADY_REGISTERED` (409), `USER_NOT_FOUND`
(404), `MERCHANT_NOT_FOUND` (404), `FORBIDDEN` (403).

---

## 3. Loan quote and schedule
Given an amount and a plan, the exact schedule of installments, before any loan exists. This is the core money calculation.

**Requirements**
1. `GET /v1/quotes?amount=...&plan=<plan code>&startDate=...` (`startDate` is optional, default today) returns the schedule.
2. The response has: `amount`, `plan`, `frequency`, `aprBasisPoints`, `startDate`, `installments[]` (`number`, `dueDate`,
   `principal`, `interest`, `total`), `totalInterest`, `totalToPay` and `notices[]` (when the first installment of a
   monthly plan moves to the next month, a notice with a sentence says why).
3. **Due dates:**
   * `BIWEEKLY`: the first installment is due 14 days after the start date, the next ones every 14 days.
   * `MONTHLY`: the first installment is due on the last day of the start date's month, and the next ones on the last day
     of each following month. If fewer than 15 days are left in the start date's month (counting from the start date to the
     last day of the month), the first installment is due on the last day of the next month instead, so a customer always
     has time before the first payment. So a purchase on March 10 with 3 installments is due on March 31, April 30 and
     May 31, and one on March 20 is due on April 30, May 31 and June 30.
4. **Interest:** simple interest on the remaining principal, with equal installments (an amortized loan). The rate per
   period is `apr` divided by 26 for `BIWEEKLY` and by 12 for `MONTHLY`. With 0% APR, the amount is split in equal parts.
   Every period counts the same, whatever the days between the dates (so a first installment due in 3 days costs the
   same interest as one due in 30).
5. **Rounding:** every value is in whole cents, rounded half up. The first installments are equal, and the last one takes
   the difference, so the principals always add up to the amount exactly and the totals are the sum of the installments.
   No installment can be 0 or negative.
6. The same inputs always give the same result.
7. The amount must be within the plan's min and max, and the start date cannot be in the past.
8. The problems are told in this order, each group all at once: what cannot be read, then the values that break a rule
   (amount not greater than 0, start date in the past), then the plan (not found, retired, amount outside its limits, or
   too small to split).

**Out of scope:** variable rates, down payments other than the first installment, other currencies.
**Errors:** `VALIDATION_FAILED`, `PLAN_NOT_FOUND` (404), `PLAN_RETIRED` (422), `AMOUNT_NOT_ALLOWED_FOR_PLAN` (422), `AMOUNT_TOO_SMALL_FOR_PLAN` (422).

**Examples** (to be generated for the ticket): $100.00 in PAY_IN_4 gives four installments of $25.00; $100.01 gives
$25.00, $25.00, $25.00 and $25.01; $300.00 in MONTHS_3 on March 10 gives $100.00 on March 31, April 30 and May 31, and on March 20 gives them on April 30,
May 31 and June 30;
$1,000.00 in MONTHS_12 at 30% gives a schedule whose principals add up to $1,000.00.

---

## 4. Credit decision
Decides whether a customer can take a loan for an amount, and says why.

**Requirements**
1. A decision has: `customerId`, `amount`, `result` (`APPROVED` or `DECLINED`), `reasons[]`, `decidedAt`. Every decision
   is stored, approved or not.
2. Rules (all must hold to approve):
   * `AMOUNT_EXCEEDS_AVAILABLE_CREDIT`: the amount is at most `creditLimit` minus the principal still unpaid in the
     customer's active loans.
   * `HAS_OVERDUE_INSTALLMENT`: the customer has no installment overdue.
   * `TOO_MANY_ACTIVE_LOANS`: at most 3 active loans (proposed).
3. A declined decision lists every rule that failed, not only the first one.
4. `POST /v1/customers/{customerId}/credit-decisions` with `{ "amount": ... }` returns the decision (201). It does not
   create a loan.
5. The rules about active loans and overdue installments (2) read the customer's loans through an OUT port. Until loans
   exist (7), its implementation says the customer has none; 7 replaces it with the real one.
6. A decision is valid for 15 minutes (proposed). Loan creation (7) reuses a valid approval for the same customer and
   amount, and decides again otherwise.

**Out of scope:** credit bureau data, scoring, adverse action letters.
**Errors:** `VALIDATION_FAILED`, `CUSTOMER_NOT_FOUND`, `FORBIDDEN`. A decline is not an error: it is a 201 with
`DECLINED`.

---

## 5. Idempotency
Retrying a request that changes something never does it twice. Built in `specs/LOAN_APP-8_idempotency`.

**Requirements**
1. Operations marked in this roadmap accept an `Idempotency-Key` header (a string of up to 64 characters). Without it,
   they are rejected with `VALIDATION_FAILED`.
2. The service remembers the key of every operation that was done. It does not remember the answer or who sent it, so
   a key is used once, whoever sends it.
3. The same key again changes nothing and is told the operation was already performed (409 `OPERATION_ALREADY_PERFORMED`).
   The request is not compared with the first one.
4. Two requests with the same key at the same time: both are processed, and the one that finds the key already stored is
   undone and told the same; never both done.
5. A key never expires: once an operation was done with it, it cannot be used again.
6. An operation that was refused or failed does not keep its key, so it can be retried.

**Out of scope:** idempotency on reads, storing the answer, comparing the request.
**Errors:** `OPERATION_ALREADY_PERFORMED` (409, proposed: the code and status are decided in the ticket's design).

---

## 6. Checkout sessions
How a merchant starts a purchase.

**Requirements**
1. `POST /v1/checkout-sessions` (merchant, idempotent) with `amount`, `merchantReference` (their order id, up to 64
   characters) and `returnUrl`. Returns 201 with `id`, `status` `OPEN`, `expiresAt` and the plans available for that amount
   (1), each with its quote (3).
2. A session expires 30 minutes after creation (proposed). `GET /v1/checkout-sessions/{sessionId}` shows it, with status
   `OPEN`, `COMPLETED` (a loan was created from it) or `EXPIRED`. Expiry is calculated from the clock when it is read;
   nothing has to run.
3. The merchant can read their own sessions only. The customer who opens the session can read it too (the session
   carries no customer until a loan is created).
4. A merchant cannot create two sessions with the same `merchantReference` (409), unless the earlier one expired.
5. `returnUrl` must be an `https` URL (or `http://localhost` in the local profile).

**Out of scope:** the page the customer sees (webapp), carts and line items, webhooks to the merchant (see `out_of_scope_v1.md`).
**Errors:** `VALIDATION_FAILED`, `MERCHANT_NOT_FOUND`, `DUPLICATE_MERCHANT_REFERENCE` (409), `CHECKOUT_NOT_FOUND`,
`CHECKOUT_EXPIRED` (409).

---

## 7. Loans
The customer accepts a plan in a checkout session, and a loan is created.

**Requirements**
1. `POST /v1/checkout-sessions/{sessionId}/loans` (customer, idempotent) with `plan` (code) and `paymentMethodId`. Returns
   201 with the loan.
2. In one transaction: the session must be `OPEN`; the credit decision (4) must approve; the loan and its schedule (3,
   with the start date today) are saved; the session becomes `COMPLETED`. If anything fails, nothing is saved.
3. A loan has: `id`, `customerId`, `merchantId`, `sessionId`, `paymentMethodId`, a copy of the plan's terms (`planCode`,
   `apr`, `frequency`, `installments`), `amount`, `status`, `installments[]` and `createdAt`. The schedule is saved as it was quoted and never recalculated, except by a refund (11) or a payoff (10).
4. **Status:** `ACTIVE` → `PAID_OFF` (all installments paid) or `REFUNDED` (fully refunded). No other changes are
   possible; any other attempt is rejected.
5. Each installment has a status: `SCHEDULED`, `PAID`, `OVERDUE` (the due date is past and it is not paid; calculated from
   the clock when read, nothing has to run).
6. Nothing is charged when the loan is created, whatever the plan: no installment is due that day. The automatic
   collection (12) charges each installment on its due date with the loan's payment method.
7. Two customers cannot use the same session: the second request gets `CHECKOUT_ALREADY_COMPLETED` (409), also when the
   two requests arrive together (a lock or a version check on the session).
8. `GET /v1/customers/{customerId}/loans` lists the customer's loans (paged; filter by `status`).
   `GET /v1/loans/{loanId}` shows one with its schedule. Only the customer can read their loans.

**Out of scope:** changing the plan after creation, transferring loans.
**Errors:** `CHECKOUT_NOT_FOUND`, `CHECKOUT_EXPIRED`, `CHECKOUT_ALREADY_COMPLETED`, `CREDIT_DECLINED` (422, with the
reasons), `LOAN_NOT_FOUND`, `PAYMENT_FAILED` (422).

---

## 8. Ledger (out for now)
Left out for now, by decision: nothing in the product as it is going needs it, since no real money moves. Its specification
is kept in `out_of_scope_v1.md`, section 6, and it is in `specs/TODO.md`. The number stays so the others do not change.

---

## 9. Payments
A customer pays an installment.

**Requirements**
1. `POST /v1/loans/{loanId}/payments` (customer, idempotent) with `installmentNumber` and `paymentMethodId`. It pays that
   installment completely (no partial payments, proposed). Returns 201.
2. A payment method is a stored token (a string) of a fake payment provider. The provider is an OUT port with a fake
   implementation that can be told to fail (for tests and demos): `approve`, `decline`, `timeout`.
3. States of a payment: `PENDING` → `SUCCEEDED` or `FAILED`. On `SUCCEEDED`, the installment is `PAID`, the ledger is
   written (8) and, if it was the last one, the loan is `PAID_OFF`. On `FAILED`, nothing else changes.
4. Installments are paid in order: paying number 3 while number 2 is unpaid is rejected.
5. An installment already paid is rejected (`INSTALLMENT_ALREADY_PAID`, 409), also if two payments arrive together.
6. The call to the provider is made outside the database transaction. A timeout leaves the payment `PENDING`; a later
   request (or the automatic collection, 12) asks the provider for its real state before doing anything else, so a
   customer is never charged twice.
7. `GET /v1/loans/{loanId}/payments` lists the payments of a loan, including the failed ones.

**Out of scope:** real card or bank processing, saved-method management, changes to a loan's plan, partial payments (see
`out_of_scope_v1.md`).
**Errors:** `LOAN_NOT_FOUND`, `INSTALLMENT_NOT_FOUND`, `INSTALLMENT_ALREADY_PAID`, `INSTALLMENT_OUT_OF_ORDER` (409),
`PAYMENT_FAILED` (422), `PAYMENT_PENDING` (409).

---

## 10. Early payoff
A customer pays the whole loan at once, and pays less interest.

**Requirements**
1. `GET /v1/loans/{loanId}/payoff-quote` returns what is needed today to close the loan: the unpaid principal plus the
   interest accrued up to today, nothing else (no penalty). The interest of the installments not yet due is not charged.
2. Interest accrued up to today is simple interest on the unpaid principal since the last paid due date (or since the
   loan was created, if none was paid), per day, with the APR divided by 365. Rounded half up to the cent.
3. `POST /v1/loans/{loanId}/payoff` (customer, idempotent) charges that amount, as a payment (9), closes every unpaid
   installment and sets the loan `PAID_OFF`. The quote it charges is calculated again when the request is processed.
4. If the customer paid early, the interest saved is shown (`interestSaved`) and the ledger reflects it.
5. A loan that is not `ACTIVE` cannot be paid off.

**Out of scope:** partial prepayments.
**Errors:** `LOAN_NOT_FOUND`, `LOAN_NOT_ACTIVE` (409), `PAYMENT_FAILED`.

---

## 11. Refunds
A merchant returns money for a purchase, fully or in part.

**Requirements**
1. `POST /v1/loans/{loanId}/refunds` (merchant, idempotent) with `amount` and `reason`. The merchant can only refund its own
   loans.
2. The total refunded can never exceed the loan amount.
3. Effect on the schedule, in this order: the refund first reduces the unpaid principal, starting from the last
   installment; if the customer has already paid more than the new amount, the difference is given back to the customer.
4. The remaining installments are recalculated with the same rules as 3 (same plan, same rate, the remaining dates). The
   interest never goes up because of a refund.
5. The refund to the customer goes through the payment provider (9, fake). If it fails, the refund is not recorded.
6. A full refund sets the loan `REFUNDED` (and the unpaid installments disappear).
7. The ledger is written (8) in the same transaction, with the reverse movements.
8. Interest already paid is never given back, even if it was charged on a balance that included the refunded amount
   (`out_of_scope_v1.md`). Only what the customer owes from now on goes down.
9. `GET /v1/loans/{loanId}/refunds` lists them.

**Out of scope:** disputes, chargebacks, giving back interest already paid (see `out_of_scope_v1.md`).
**Errors:** `LOAN_NOT_FOUND`, `FORBIDDEN`, `REFUND_EXCEEDS_LOAN_AMOUNT` (422), `LOAN_NOT_ACTIVE` (409).

---

## 12. Automatic collection
Installments due today are charged without the customer doing anything.

**Requirements**
1. A job runs every day at a configured time (proposed: 06:00 UTC). It finds the installments due that day or earlier
   whose loan is `ACTIVE`, and charges them like a payment (9) with the loan's payment method.
2. Several instances of the service can run: only one runs the job at a time (a lock in the database).
3. Retries: a failed charge is tried again the next 3 days (proposed). After that, the installment stays `OVERDUE`
   and the job stops charging it. No late fee is added.
4. An overdue installment blocks new loans for that customer (4.2) until it is paid.
5. Every attempt is stored (installment, date, result, reason) and can be listed by an operator (16).
6. The job is idempotent: running it twice on the same day charges nobody twice.
7. One failing charge does not stop the others.
8. The job is a normal service call with the date as a parameter, so tests can run it for any day.

**Out of scope:** emails or notifications to the customer, a payment-reminder schedule.

---

## 13. Domain events (not in version 1)
Left out of version 1 on purpose. Its specification is kept in `out_of_scope_v1.md`, section 5, so it can come back as a
ticket later. The number stays so the others do not change.

---

## 14. Metrics and health
To see how the service is doing and to be alerted (the position asks for operating what we build).

**Requirements**
1. Metrics (Micrometer, in Prometheus format at `/actuator/prometheus`): loans created (by plan), credit decisions (by
   result), payments (by result), amount collected, installments overdue (a gauge), the duration of the collection job.
2. Health: `/actuator/health` with liveness and readiness. Readiness is down if the database is not reachable.
3. Metrics and health are not under the API's version path and are not documented in the OpenAPI spec.
4. A document, `docs/OPERATIONS.md`, lists each metric, what it means and an alert that should be defined for it (e.g. no
   successful collection job for more than 26 hours).
5. Logs written for money operations include the loan id, never customer data such as names or emails.

**Out of scope:** the monitoring system, dashboards, on-call rotations.

---

## 15. Loan history
A readable timeline of what happened to a loan. It is built when it is asked for, from what the other features already
store: it needs no table of its own and no events.

**Requirements**
1. `GET /v1/loans/{loanId}/history` returns the timeline of the loan, from oldest to newest. Each entry has `type`,
   `occurredAt`, `summary` (a short sentence) and, when there is one, `amount`.
2. Where each kind of entry comes from:

   | type | Source | `occurredAt` |
   |------|--------|--------------|
   | `LOAN_CREATED` | the loan (7) | when it was created |
   | `PAYMENT_SUCCEEDED` | the payments (9) | when the payment succeeded |
   | `PAYMENT_FAILED` | the payments (9) | when the attempt failed |
   | `INSTALLMENT_OVERDUE` | the schedule (7) and the clock | the day after the due date, for an installment that is overdue now or was paid after its due date |
   | `REFUND` | the refunds (11) | when it was made |
   | `LOAN_PAID_OFF` | the loan (7) | when the last installment was paid, or the payoff (10) |

3. Entries with the same time are ordered by the order in which they were created, so the result is always the same.
4. Only the customer, and the merchant of the loan, can read it. The customer does not see internal data (the provider's raw
   answers).
5. It is paged.
6. It shows only what is stored. A change that leaves no trace in the data (for example, a retry that was not stored) does
   not appear.

**Out of scope:** exports, search across loans, entries for domain events (see `out_of_scope_v1.md`, section 5).
**Errors:** `LOAN_NOT_FOUND`, `FORBIDDEN`.

---

## 16. Operations API
What a person on the support team needs.

**Requirements**
1. An operator is a user: the gateway sets `Requesting-User-Id`, and every operation here checks that this user is
   an operator, and so do plan management (1) and merchant creation (2.4). The check itself is built in feature 1, the first
   one that needs it.
2. `GET /v1/ops/loans?status=OVERDUE` lists loans with overdue installments, with the days overdue and the amount, from the
   one overdue the longest (paged).
3. `GET /v1/ops/collection-attempts?loanId=...` lists the attempts of 12.5.
4. `POST /v1/ops/loans/{loanId}/collect` (idempotent) tries to charge the due installments of a loan now, as the job does.
5. `GET /v1/ops/ledger-check` runs the consistency query of 8.5 and returns the loans that do not agree (none, if all is
   well).
6. `POST /v1/merchants` (2.4) is an operator operation.
7. Every call is logged with the operator id.

**Out of scope:** a screen for it, roles other than "operator".

---

## 17. Container image and deployment (later)
So the service can run where the position says it runs: containers on Kubernetes with MySQL.

**Requirements**
1. A `Dockerfile` that builds a small image of the service, running as a non-root user.
2. Kubernetes manifests (deployment, service, config map, secret reference) with liveness and readiness probes (14.2).
3. A CI pipeline (GitHub Actions) that runs `./mvnw verify` on every push.
4. Configuration only through environment variables in the `prod` profile.

**Conflict to decide:** `docs/STACK.md` says "We do not build a Docker image for the service itself". This feature
needs that line to change.
**Out of scope:** a real cluster, a cloud account, infrastructure as code.

---

## 18. Plain-language loan explanation (later)
Shows how the project can use AI in the product, with guardrails.

**Requirements**
1. `GET /v1/loans/{loanId}/explanation` returns a short text that explains the loan to its customer in plain words: what they
   owe, when, what the next payment is and what happens if they pay it off early.
2. The text is written by an LLM through an OUT port. The model receives only the loan's data (never names or emails) and
   a fixed instruction. The numbers in the text must match the loan's: the service checks that every amount and date in
   the text appears in the loan's data, and returns a plain template instead if one does not.
3. It never gives financial advice, promises or any statement about the customer's credit.
4. The answer is cached per loan and version of its data.
5. If the model is not reachable, the template is returned. The endpoint never fails because of the model.
6. Tests use a fake model, never the real one.

**Out of scope:** a chat, free questions, other languages.

---

## 19. Loan state on a date (simulation)
What a loan would look like on a day the customer picks. Nothing is stored and no money moves: it is worked out from the
loan's schedule (7) and the date. This is what the customer's dashboard shows. Proposed, to be discussed when it becomes a
ticket.

**Requirements**
1. `GET /v1/loans/{loanId}/state?date=...` (`date` is optional, default today) returns the state of the loan on that date.
2. An installment is counted as paid when its due date is on or before the date, as if it had been collected that day. So
   with monthly installments, on the last day of month 6 six are paid, and the day before only five.
3. The answer has: the date, the installments paid (with their due dates and amounts), the installments still to pay (the
   calendar of what is left), the principal and the interest paid so far and still to pay, and the next due date (none if
   all are paid).
4. A date before the loan was created is refused. A date after the last installment shows the loan as paid off.
5. Only the customer of the loan can read it.

**Out of scope:** real payments, late or missed payments, early payoff, anything stored.
**Errors:** `VALIDATION_FAILED`, `LOAN_NOT_FOUND`, `FORBIDDEN`.

---

## Decisions taken
The product (with plans in the database and managed through the API), interest as simple interest with equal installments,
monthly plans due at the end of the month (and of the next one if fewer than 15 days are left), the suggested order of
tickets, and what is left out of version 1 (`out_of_scope_v1.md`). Anything new that comes up while writing a ticket's
spec is discussed then.

## Questions open
The goal above (no real money moves) leaves these features without an obvious place, to be decided one at a time:
* 9 Payments, 10 Early payoff, 11 Refunds and 12 Automatic collection: they move money and keep payments. Do they stay, in
  a simulated form, or are they dropped?
* 14 Metrics and health, 15 Loan history and 16 Operations API: they read what payments and collection store.
* 4 Credit decision: it reads the customer's active loans and overdue installments, which a simulation never makes overdue.
