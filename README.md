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

## Code quality (SonarQube)
SonarQube runs locally in its own Compose project (compose.sonar.yaml), separate from the app's database. You start
and stop it (an agent finishing a layer starts it if it is not running, and says so):
```
./sonar up       # starts it and waits until it is ready: http://localhost:9000
./sonar down     # stops it (its data is kept in named volumes)
./sonar status   # tells whether it is running and ready
```
* It needs about 2 GB of RAM while running: give Docker Desktop enough memory.
* First login: admin / admin (SonarQube asks you to change the password).
* Token for the analysis: in SonarQube, My Account -> Security -> generate a token, and export it as `SONAR_TOKEN`.
  It is a secret: never commit it.
* Analysis, at the end of every layer: `./mvnw test jacoco:report sonar:sonar`
* Rules, quality gate and won't-fix decisions are exported to `sonarqube/` (`./sonar export`) and restored on a fresh
  server with `./sonar restore`. See `sonarqube/README.md`.
* IDE (optional): install SonarQube for IDE in IntelliJ, add a connection to http://localhost:9000 with a token and
  bind this project (connected mode). Issues then show up while you type.

## Profiles
* `local` (default): the developer's machine, with the MySQL from `compose.yaml`.
* `prod`: API docs and Swagger UI are disabled. The datasource must be provided by the environment.
