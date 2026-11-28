# todo

Backend service for a todo app. What it does is in `docs/SPEC.md`, the technologies in `docs/STACK.md`, and the
structure and rules in `docs/ARCHITECTURE.md`.

## Prerequisites
* A JDK 25 or newer (the code is compiled for Java 25).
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
   * Swagger UI: http://localhost:8080/todo-app/swagger-ui.html
   * OpenAPI spec: http://localhost:8080/todo-app/v3/api-docs

Stop the database with `docker compose stop` (keeps the data) or `docker compose down -v` (deletes the data).

## Test
| What to run | Command |
|-------------|---------|
| Normal tests only | `./mvnw test` |
| End-to-end tests only | `./mvnw verify -DskipUTs` |
| Everything (normal tests first, end-to-end tests last) | `./mvnw verify` |

* End-to-end tests live in `src/test/java/.../todo/e2e` and only run in `./mvnw verify`, after the normal tests
  passed.
* Docker must be running because the tests use TestContainers: it starts a MySQL container for the test run by
  itself and removes it afterwards. You don't have to start any container to run the tests.
* Database tests use that container, never the local database, which does not need to be running.
* Non-database tests run in parallel; database tests run one after another and roll back their changes.
* `ArchitectureTest` fails the build when a rule from `docs/ARCHITECTURE.md` is broken.

## Profiles
* `local` (default): the developer's machine, with the MySQL from `compose.yaml`.
* `prod`: API docs and Swagger UI are disabled. The datasource must be provided by the environment.
