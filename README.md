# loan-app

A backend service for a Loan APP, written in Kotlin with Spring Boot and MySQL. It is a REST API behind a gateway
that authenticates users.

The technologies are in `docs/STACK.md`, the structure and rules in `docs/ARCHITECTURE.md`, how tests are written in
`docs/TESTING.md`, and how we work in `docs/WAY_OF_WORKING.md`. Each piece of work is a ticket in `specs/`.

## The API
Every endpoint is under the context path (`/loan-app` locally) and `/v1`, and is documented in Swagger UI. The gateway
authenticates users and sends the id of the user who makes the request in the `Requesting-User-Id` header.

| Endpoint | Who | What |
|----------|-----|------|
| `POST /v1/payment-plans` | operator | Creates a payment plan. |
| `GET /v1/payment-plans/{planId}` | anyone | Reads a plan, active or retired. |
| `GET /v1/payment-plans` | anyone; operator for `status=ALL` | Lists the active plans, or all of them with `?status=ALL`; `?amount=` keeps the plans that accept that purchase. |
| `PATCH /v1/payment-plans/{planId}` | operator | Retires a plan (`{ "status": "RETIRED" }`). |
| `GET /v1/quotes?amount=&plan=&startDate=` | anyone | The schedule of a purchase (`amount` in cents) paid with the plan that has that code; `startDate` (`yyyy-mm-dd`) is optional, default today. It stores nothing. |
| `POST /v1/users` | the login application only | Registers a user: an optional `id` (without it, the service assigns the next free one, always above 500: the ids up to 500 are kept for special users such as operators), `firstName`, `lastName`, `age` (18 to 120) and `email` in the body. It needs no `Requesting-User-Id`. |
| `GET /v1/users/{userId}` | that user | Reads a user's data. Nobody else can, an operator included. |
| `POST /v1/merchants` | operator | Registers a merchant (`{ "name": "Book Store" }`). It needs the `Idempotency-Key` header. |
| `GET /v1/merchants/{merchantId}` | operator | Reads a merchant. |
| `POST /v1/users/{userId}/loans` | that user | Takes a loan: `merchantId`, `amount` (in cents), `plan` (a plan code) and an optional `startDate` (`yyyy-mm-dd`, default today) in the body. The loan has the schedule that `GET /v1/quotes` gives. It needs the `Idempotency-Key` header. Nothing is charged. If the credit decision declines it, nothing is saved, the key stays unused and the answer is a 422 `CREDIT_DECLINED` with every reason. |
| `GET /v1/users/{userId}/loans` | that user | Lists the user's loans, newest first, each with its installments. |
| `GET /v1/users/{userId}/loans/{loanId}` | that user | Reads one of the user's loans. A loan of another user is "not found", as one that does not exist. |
| `GET /v1/users/{userId}/credit-decisions?amount=` | that user | Whether the user could take a loan for that purchase (`amount` in cents): `APPROVED` or `DECLINED` with every rule that failed. A decline is a 200 answer. It stores nothing and creates no loan. |

An operator is a user whose id is in `app.authorization.operator-ids`: `application.properties` lists user 1, in every
profile, and the environment can replace the list (`APP_AUTHORIZATION_OPERATOR_IDS`).

`POST /v1/users` has no authorization: **it must be reachable only by the login application** (through the network or
the gateway). A new user gets the credit limit in `app.users.default-credit-limit` (in cents, $1,500.00 by default). Who
is a user, a customer or a merchant is in `specs/IMPORTANT_NOTES.md`.

The credit decision is worked out every time from the user's credit limit and loans. A user can have the number of active
loans in `app.credit.max-active-loans` (3 by default): the next one is declined. The rules are in
`specs/LOAN_APP-10_credit-decision/1_spec.md`.

An operation that must not be done twice needs an `Idempotency-Key` header: a text of up to 64 characters that the caller
makes up. For now registering a merchant and taking a loan do. A key can be used once, for ever, by anyone, so callers should make
them random (a UUID is fine). A repeat gets a 409 `OPERATION_ALREADY_PERFORMED` ("The operation has already been
performed.") and nothing is done. A request that was refused or failed keeps no key. The service remembers only the key:
not the answer, not who sent it, and it does not compare the request with the first one.

## Prerequisites
* A JDK 25 or newer (the Kotlin code is compiled for Java 25).
* Docker, running. It is used for the local database and by the tests (through TestContainers, see Test).
* Nothing else: Maven comes with the project (`./mvnw`).

## Run locally
1. Start the local MySQL (data is kept between restarts):
   ```
   docker compose up -d
   ```
2. Start the app (the `local` profile is used by default):
   ```
   ./mvnw spring-boot:run
   ```
   On startup, Flyway applies any pending migrations.
3. Open:
   * Swagger UI: http://localhost:8080/loan-app/swagger-ui.html
   * OpenAPI spec: http://localhost:8080/loan-app/v3/api-docs

   (`/loan-app` is `PROJECT_CONTEXT_PATH` in `.env`.)

Stop the database with `docker compose stop` (keeps the data) or `docker compose down -v` (deletes the data).

## Example payment plans
Payment plans live in the database and operators create them through the API, so a new database has none. To try the
service with the four example plans of `specs/ROADMAP.md` (`PAY_IN_4`, `MONTHS_3`, `MONTHS_6`, `MONTHS_12`), start the
application as above and run:
```
./scripts/load-example-plans.sh
```
It calls `POST /v1/payment-plans` as operator 1, the one the `local` profile lists (`app.authorization.operator-ids`).
A plan that already exists is skipped, so it can be run again; any other answer stops it with the error. To load them
into another running service: `USER_ID=<id> ./scripts/load-example-plans.sh <host>`, with the IP or the name of the
machine (default `localhost`). It calls `http://<host>:8080/loan-app`.

It is a script, and not a migration, because the tests run with the `local` profile too and must start with an empty
table.

## Users and a merchant for production
A new production database has no users and no merchants. To register an operator (id 1), a customer (id 1000) and one
merchant, run from a place the service lets in (`POST /v1/users` has no authorization):
```
./scripts/load-prod-users.sh <host>
```
`<host>` is the IP or the name of the machine where the service runs, like `localhost`. The script calls
`http://<host>:8080/loan-app` and stops if it gets no host. The merchant is registered as operator 1, the
one `application.properties` lists; being an operator does not come from the script. If production sets
`APP_AUTHORIZATION_OPERATOR_IDS`, that list must include 1. What already exists is skipped, so it can be run again. It is a script, and not a migration, for the same reason
as the plans.

## Test
| What to run | Command |
|-------------|---------|
| Normal tests only | `./mvnw test` |
| End-to-end tests only | `./mvnw verify -DskipUTs` |
| Everything (normal tests first, end-to-end tests last) | `./mvnw verify` |

* End-to-end tests live in the `e2e` package under the root package and only run in `./mvnw verify`, after the
  normal tests passed.
* Docker must be running because the tests use TestContainers: it starts a MySQL container for the test run by
  itself and removes it afterwards. You don't have to start any container to run the tests.
* Database tests use that container, never the local database, which does not need to be running.
* Non-database tests run in parallel; database tests run one after another and roll back their changes.
* `ArchitectureTest` fails the build when a rule from `docs/ARCHITECTURE.md` is broken.

## Code quality (SonarQube)
SonarQube runs locally in its own Compose project, "sonarqube" (compose.sonar.yaml), separate from the app's database.
Every project made from this template uses that same server, each as its own SonarQube project (keyed by the
technical name derived from `PROJECT_ID`, which must therefore be unique). You start and stop it (an agent finishing a
layer starts it if it is not running, and says so):
```
./sonar up       # starts it and waits until it is ready: http://localhost:9000
./sonar down     # stops it for every project (its data is kept in named volumes)
./sonar status   # tells whether it is running and ready
./sonar report   # shows the last analysis: the quality gate's conditions and the open issues
```
* It needs about 2 GB of RAM while running: give Docker Desktop enough memory.
* First login: admin / admin (SonarQube asks you to change the password).
* Token for the analysis: in SonarQube, My Account -> Security -> generate a token, and put it in `sonar.token` in
  `~/.m2/settings.xml` (or export it as `SONAR_TOKEN`). It is a secret: never commit it.
* The SonarQube version in `compose.sonar.yaml` is shared too: upgrading it in one project upgrades the server for
  all of them, so keep it the same in every copy.
* Analysis, at the end of every layer: `./mvnw test jacoco:report sonar:sonar`
* Rules, quality gate and won't-fix decisions are exported to `sonarqube/` (`./sonar export`) and restored on a fresh
  server with `./sonar restore`. See `sonarqube/README.md`.
* IDE (optional): install SonarQube for IDE in IntelliJ, add a connection to http://localhost:9000 with a token and
  bind this project (connected mode). Issues then show up while you type.

## Static analysis (detekt and Semgrep)
They look for bugs and security problems that SonarQube misses. Both run in `./mvnw verify`, after the tests, and a
finding fails the build. Run them at the end of every layer, together with SonarQube.

| What to run | Command |
|-------------|---------|
| detekt alone | `./mvnw dependency:copy@detekt-cli exec:exec@detekt` |
| Semgrep alone | `./mvnw exec:exec@semgrep-rules exec:exec@semgrep` |
| Skip detekt | `-DskipDetekt` |
| Skip Semgrep | `-DskipSemgrep` |

* detekt runs with all its rules. Its configuration and exclusions are in `detekt.yml`, each with the reason next to it.
  It has no Maven plugin: the build downloads its command-line tool into `target/detekt`.
* Semgrep needs Docker and, the first time, network: it pulls its image and downloads its rules. Your code is never
  uploaded and metrics are off.
* The Semgrep rules are downloaded by `./semgrep-rules` into `.semgrep-rules/`, never committed (their licence does not
  allow redistributing them). The script pins one commit of `semgrep/semgrep-rules`; to use newer rules, change that
  commit and run the script. Semgrep exclusions go in `.semgrepignore`, each with the reason.

## Profiles
* `local` (default): the developer's machine, with the MySQL from `compose.yaml` (database: `loanapp`; user and password: `app`).
* `prod`: API docs and Swagger UI are disabled. The datasource must be provided by the environment.
