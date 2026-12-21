# Important notes

Decisions about the business that every ticket has to know, and that belong neither to one ticket's spec nor to the
technical docs in `docs/`. When one changes, it is changed here, in the same change that changes the code.

## Users, customers and operators
* We handle **users**: people with an account on the platform. The account, its password and its sign-in are in a
  separate **login application**. This service never gets a password.
* A **customer** is, for the time being, a user who is not an operator. There is no model of its own.
* An **operator** is a user of our own team. The login application must not give an ordinary user the id of an operator.
* The ids of the operators are in the property `app.authorization.operator-ids` (`application.properties` lists operator 1,
  in every profile; the environment can replace the list, `APP_AUTHORIZATION_OPERATOR_IDS`). An operator is not a different kind
  of caller: the same `Requesting-User-Id` header says who they are. The services of the operations that are for
  operators check it first, with `OperatorAuthorization` (`domain/authorization`): for a user who is not an operator, or
  for no user, they answer 403.
* The operations that manage the service's own data (the payment plans, the merchants) are for operators only. Reading
  the active payment plans and asking for a quote are open to anyone.
* A user's own data is for that user alone. Being an operator gives no access to other users' data (`specs/TODO.md`).

## Registering a user
* The login application registers a user here once the user has an account (`POST /v1/users`). It is the one operation with no authorization, because nobody is signed in yet.
* So **it must be reachable only by the login application**, through the network or the gateway: whoever can call it can
  register any id, an operator's included.
* The id is optional. A user registered without one gets the next free id, always **above 500**: the ids up to 500 are kept
  for special users such as the operators, who are registered with the id they are given. An id that is given is saved as
  it is, whatever its value, and one above the counter moves the counter past it. The database assigns it (the id is
  `AUTO_INCREMENT`, starting at 501), so two registrations at once never get the same id. A registration that fails may
  leave a gap, and an id is never reused. Nothing checks that a given id is above or below 500.
* A new user gets the default credit limit ($1,500.00, `app.users.default-credit-limit`). Changing it does not change
  the users already registered.

## Merchants
* A merchant is a business that sells to customers. It is **not a user**: it never signs in or borrows.
* Merchants cannot register themselves: an operator registers them, and only operators can read them.

## Loans
* A loan belongs to the user who took it, and only that user can see it or list their loans. An operator gets no access
  to another user's loans. A loan of another user is answered as "not found", exactly as one that does not exist, so
  nobody learns that it is there.
* A loan is saved with its schedule as it was quoted, and keeps a copy of the plan's terms (code, frequency and rate). It
  is never recalculated, and a later change to the plan does not touch it. Its start date is the one given, or the day
  the request arrives.
* An installment has a state: paid, not paid, or none. None means not paid yet and not due. A new loan's installments have
  none, until the loan state on a date (the simulation) sets it. A loan is `ACTIVE`; the other statuses (paid off,
  refunded) are in `specs/TODO.md`.
* Taking a loan charges nothing.

## Credit decision
* A decision is worked out every time it is asked for, from the user's credit limit and loans. It is never stored and an
  approval is never reused: taking a loan decides again. The log is the only record of it.
* The credit used is what is still to be paid on the user's active loans: the total (interest included) of their
  installments that are not paid yet: with the state not paid, or with no state. A paid one does not count. An installment is
  overdue when its due date is before today and its state is not paid; one with no state is not.
* A user can have 3 active loans (`app.credit.max-active-loans`): the 4th is declined.

## No real money moves
* The product is a simple app in which a customer sees the quotes for a purchase, picks a plan, creates a loan, and, from their
  dashboard, picks a date and sees the state of the loan on that day. No payment is ever made: the state is a simulation
  worked out from the loan's schedule and the date (an installment counts as paid when its due date is on or before the
  date picked).
* The webapp is not built here. This service only gives it what it needs.

## Request keys
* A request key makes a retry safe: once an operation was done with a key, the same key is told that the operation was
  already performed, and nothing is done again.
* A key is not tied to a caller, to an operation or to a request. Another caller, another operation or another request
  with the same key gets the same answer.
* The first answer is not repeated. What an operation answers to a repetition, if something else is needed, is decided by
  each operation.
* Keys are kept for ever and never deleted, since deleting one would let it be used again. Callers have to make them up
  at random (a UUID is fine), so that two of them do not get in each other's way.
* Registering a merchant is the first operation that uses them. Taking a loan is the second. Later ones (payments,
  refunds) add theirs.

## The webapp
* The webapp is a separate project, with its own repository, tickets and docs. It talks to this service only through its
  HTTP API, documented by the OpenAPI spec that this service serves at `/v3/api-docs`.
* The tickets of this project are about the backend, and a ticket is finished with the backend's end-to-end tests.
* If a backend change has to be taken to the webapp, that is a ticket in the webapp project.

## Rule codes of a validation error
The `code` of each entry of `errors` says which rule failed. The enum `FieldViolation.Code` is the exact list; a new rule
adds its value there, and here.
* Of a request that cannot be read: `REQUIRED` (a value is missing), `INVALID` (wrong type, or not a value that exists),
  `NOT_A_NUMBER`, `NOT_ALLOWED` (only some values are), `MALFORMED` (the body is not readable).
* Of the domain: `INVALID_FORMAT`, `TOO_LONG`, `BLANK`, `OUT_OF_RANGE`, `NOT_GREATER_THAN`, `NOT_GREATER_THAN_FIELD`,
  `NOT_IN_THE_PAST`, `HAS_EMOJI`, `AT_LEAST` and `AT_MOST`.
