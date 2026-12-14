Ticket state: FINISHED

# LOAN_APP-4: Log endpoint calls and business decisions

Type: technical work, backend ticket.

## What it does
Today the only line our code writes is the `ERROR` of an unexpected 500. After this ticket the logs say when each
endpoint was called and how it was answered, and what the business decided: what was accepted, and what was refused and
why.

## Requirements

### Endpoint calls
1. Every call to an API endpoint (under `/v1`) writes one `INFO` line when it has been answered, with:
   * the HTTP method and the path, without the query string (a later endpoint could receive personal data there);
   * the status of the answer;
   * how long it took, in milliseconds;
   * the id of the requesting user (`Requesting-User-Id`), when there is one.
2. The line is written whatever the answer is: success, a refusal (400, 403, 404, 409) or an unexpected error (500).
   Calls that never reach an endpoint of ours, such as an unknown path under `/v1` or a wrong HTTP method, are logged
   too.
3. The requesting user's id is written only if it is a number. Any other value of the header is written as `invalid`,
   so a caller cannot put text of their own into the logs.

### Business decisions
4. Every change that is made writes one `INFO` line:
   * a payment plan is created: the plan's id and code, and the user id;
   * a payment plan is retired: the plan's id and code, and the user id.
5. Reading and listing decide nothing: they only get the call's line (requirement 1).
6. Every refusal writes one `WARN` line with what was asked, the reason and the user id:
   * the user is not an operator (`FORBIDDEN`);
   * the code is already taken (`PLAN_CODE_ALREADY_EXISTS`);
   * the plan is already retired (`PLAN_ALREADY_RETIRED`);
   * the plan does not exist (`PLAN_NOT_FOUND`);
   * values break a rule of the domain (`VALIDATION_FAILED`): the names of the fields, not the values that were sent.
   * a request that cannot be read (a missing field or header, a wrong type): the names of the fields.
7. A refusal is logged once, not at every layer it passes through (`docs/CODE_QUALITY.md`, LOGGING).
8. An unexpected error writes one `ERROR` line with the method, the path, the user id and the stack trace.

### Rules for every line
9. `docs/CODE_QUALITY.md`, LOGGING, applies: placeholders, one logger per class, ids and codes only. No names or other
   personal data, no credentials, and no request or response bodies. The trace and request ids are already in every line
   and are not added by hand.
10. Features built later follow the same two rules (each endpoint call, each business decision). `docs/CODE_QUALITY.md`
   and `docs/ARCHITECTURE.md` are updated to say so.
   * This changes a rule: LOGGING says `INFO` is used sparingly and "not for every method call". One line per endpoint
     call becomes a stated exception to it.

## Out of scope
* Logging the bodies of requests or responses.
* Sending logs anywhere, a log format such as JSON, retention, dashboards and alerts.
* Metrics (roadmap feature 14).
* Calls to the API documentation and Swagger UI.

## Examples
What each call writes, apart from the trace and request ids that every line already has. The exact wording of the
messages is not part of this spec. "Call" is the line of requirement 1, and "decision" the line of requirements 4 to 6. Decisions that refuse are `WARN`.
User 1 is an operator and user 7 is not.

| # | Call | Answer | Lines (`INFO` for calls and changes, `WARN` for refusals) |
|---|------|--------|-------------------------------|
| 1 | `POST /v1/payment-plans` by user 1, a valid plan | 201 | decision: plan 3 `PAY_IN_4` created by user 1. Call: `POST`, `/loan-app/v1/payment-plans`, 201, 25 ms, user 1 |
| 2 | The same by user 7 | 403 | decision: creating a plan refused, `FORBIDDEN`, user 7. Call: status 403, user 7 |
| 3 | `POST` by user 1 with a code already taken | 409 | decision: creating a plan refused, `PLAN_CODE_ALREADY_EXISTS`, code `PAY_IN_4`, user 1. Call: status 409 |
| 4 | `POST` by user 1 with `installments: 0` and a blank name | 400 | decision: creating a plan refused, `VALIDATION_FAILED`, fields `name`, `installments`, user 1. Call: status 400 |
| 5 | `POST` by user 1 with the body `{}` | 400 | refusal (`WARN`): `VALIDATION_FAILED`, the missing fields. Call: status 400 |
| 6 | `PATCH /v1/payment-plans/3` by user 1 | 200 | decision: plan 3 `PAY_IN_4` retired by user 1. Call: `PATCH`, status 200 |
| 7 | The same again | 409 | decision: retiring refused, `PLAN_ALREADY_RETIRED`, plan 3, user 1. Call: status 409 |
| 8 | `PATCH /v1/payment-plans/99` by user 1 | 404 | decision: retiring refused, `PLAN_NOT_FOUND`, plan 99, user 1. Call: status 404 |
| 9 | `GET /v1/payment-plans?amount=15000&status=ALL` by user 1 | 200 | call only: `GET`, `/loan-app/v1/payment-plans` (no query string), 200, user 1 |
| 10 | `GET /v1/payment-plans` with no user header | 200 | call only, with no user |
| 11 | `GET /v1/nothing-here` | 404 | call only: status 404 |
| 12 | `POST` with `Requesting-User-Id: abc` | 400 | refusal (`WARN`): `VALIDATION_FAILED`, field `Requesting-User-Id`. Call: user `invalid`. The text `abc` is not written |
| 13 | A call that fails unexpectedly | 500 | the `ERROR` line with the stack trace, and the call line with status 500 |
| 14 | `GET /loan-app/swagger-ui.html` | 200 | nothing |
