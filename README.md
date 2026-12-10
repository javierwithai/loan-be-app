# todo

A backend service that helps people remember things to do. Users register, then create their tasks, list them, look
one up and mark it as completed; each user only sees their own tasks. It is a REST API behind a gateway that
authenticates users.

The technologies are in `docs/STACK.md`, the structure and rules in `docs/ARCHITECTURE.md`, how tests are written in
`docs/TESTING.md`, and how we work in `docs/WAY_OF_WORKING.md`. Each piece of work is a ticket in `specs/`.

## Starting a new project from this template
This project doubles as a template. Its identity (id, Maven groupId, context path, API title) lives in `.env`, and
every place that needs it reads it from there or from Maven's artifactId.
1. Copy the project. Optionally remove `.git` and run `git init`, to start with a fresh history.
2. Edit `.env`. Each variable says what it changes and when it takes effect.
3. Run `./init-project` once. It applies what cannot be a variable: the Maven groupId and artifactId in `pom.xml`, and
   the root Java package (folders, `package`/`import` lines and `springdoc.packages-to-scan`). Running it again
   changes nothing.
4. Rewrite the description at the top of this README: what the new service is and why it exists.
5. Run `./mvnw verify`.
6. With SonarQube running (`./sonar up`): `./sonar restore`, run the analysis, then `./sonar restore` again (see
   "Code quality" below).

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

   (`/todo-app` is `PROJECT_CONTEXT_PATH` in `.env`.)

Stop the database with `docker compose stop` (keeps the data) or `docker compose down -v` (deletes the data).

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

## Static analysis (SpotBugs and Semgrep)
They look for bugs and security problems that SonarQube misses. Both run in `./mvnw verify`, after the tests, and a
finding fails the build. Run them at the end of every layer, together with SonarQube.

| What to run | Command |
|-------------|---------|
| SpotBugs alone | `./mvnw compile spotbugs:check` |
| Semgrep alone | `./mvnw exec:exec@semgrep-rules exec:exec@semgrep` |
| Skip SpotBugs | `-Dspotbugs.skip` |
| Skip Semgrep | `-DskipSemgrep` |

* SpotBugs runs with the Find Security Bugs and fb-contrib rules, at its highest effort and lowest threshold.
  Exclusions are in `spotbugs-exclude.xml`, each with the reason next to it.
* Semgrep needs Docker and, the first time, network: it pulls its image and downloads its rules. Your code is never
  uploaded and metrics are off.
* The Semgrep rules are downloaded by `./semgrep-rules` into `.semgrep-rules/`, never committed (their licence does not
  allow redistributing them). The script pins one commit of `semgrep/semgrep-rules`; to use newer rules, change that
  commit and run the script. Semgrep exclusions go in `.semgrepignore`, each with the reason.

## Profiles
* `local` (default): the developer's machine, with the MySQL from `compose.yaml` (database, user and password: `app`).
* `prod`: API docs and Swagger UI are disabled. The datasource must be provided by the environment.
