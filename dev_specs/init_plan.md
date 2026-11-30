# Initial plan: working project skeleton

## Goal
Before building any feature, set up everything from `docs/STACK.md` and `docs/ARCHITECTURE.md` and prove it works
with tests. The final proof is a test that saves an entity to a real MySQL database and reads it back.

## Decisions
* Root package: `com.javiermediavillavegas.todo`.
* The DB smoke test uses a test-only entity and migration, so nothing reaches the production schema.
* Steps are done one at a time, and only when requested.
* JDK: we use the installed JDK 27 and compile for Java 25 (`release 25`).
* Branches and commits: the step number is used as `<number>`. For example, step 4 is done in the branch
  `TODO_APP-4_add-maven-wrapper`, with commits like `[TODO_APP-4] Add Maven Wrapper`.

## Steps
1. Install Docker (done by you). TestContainers and Docker Compose need it.
2. Decide the JDK. Done: JDK 27, compiling for Java 25 (see Decisions).
3. Agree on the branch/number for the skeleton. Done: the step number is the `<number>` (see Decisions).
4. Add the Maven Wrapper (`mvnw`).
5. Set up `pom.xml`: Spring Boot parent (latest stable), Java 25, groupId `com.javiermediavillavegas`.
6. Create the Spring Boot main class in `com.javiermediavillavegas.todo`, with `spring-boot-starter` and the
   `spring-boot-maven-plugin` (for `./mvnw spring-boot:run`).
7. Add the web and test starters (`spring-boot-starter-webmvc`, `spring-boot-starter-webmvc-test`). Together they
   bring Jackson, SLF4J, JUnit (6, the version Spring Boot 4.2 ships) and Mockito.
8. Create `application.properties`: application name, virtual threads enabled and the context path (`/todo-app`).
9. Create the profile property files: local and prod (dev/test only once those environments exist). `local` is the
   default profile.
10. Add a context-load test that proves the app starts.
11. Create the package structure from ARCHITECTURE, with a `package-info.java` in each package.
12. Add ArchUnit tests:
    * the dependency rule
    * models use only the JDK
    * OpenAPI annotations only in controller
    * no cycles between services
13. Add Docker Compose with MySQL for local development.
14. Add local datasource properties pointing to the Compose MySQL.
15. Add Spring Data JPA and the MySQL driver. Set `ddl-auto=validate` and `open-in-view=false`.
16. Add Flyway (`spring-boot-starter-flyway` + `flyway-mysql`) with an initial, empty baseline migration.
17. Check the app starts against local MySQL and Flyway applies the migrations.
18. Add TestContainers (JUnit + MySQL).
19. Set up a shared MySQL container per test suite, with migrations run once and `@ServiceConnection`.
20. Create the test-only smoke table (a repeatable migration in `db/testmigration`, added to Flyway by the test
    configuration), entity and repository.
21. Add the smoke test: save the entity and read it back, rolling back with a transaction.
22. Add a test proving the rollback isolates DB tests from each other.
23. Configure JUnit: non-DB tests in parallel, DB tests sequentially, through the `@DatabaseTest` annotation.
24. Add a `Clock` bean (UTC) in configuration, with a unit test checking it is `Clock.systemUTC()`.
25. Add the `@ConfigurationProperties` record pattern, with one test-only example and a binding test.
26. Add springdoc OpenAPI: scan only the controller package, disabled in prod.
27. Add the `@RestControllerAdvice` with the error format (see ERRORS in ARCHITECTURE.md), tested with `@WebMvcTest`.
28. Add a `@WebMvcTest` slice test that proves the controller test setup works. Covered by step 27.
29. Check Swagger UI and `/v3/api-docs` respond under the context path, and are off with the prod profile. Add the
    API docs title, description and version (from properties, version from the Maven project).
30. Run `./mvnw verify` from a clean clone, and add `README.md` (how to build, run and test).
31. Add the MockServer test dependencies (TestContainers module + client).
32. Add the shared MockServer container and `@MockServerTest` (exclusive lock + reset before each test). Unmatched
    requests answer 404 (proxying turned off).
33. Add the MockServer smoke test: record a request -> response, make that request and verify the response.
34. Make compiler warnings fail the build (`-Xlint:all,-processing` + `-Werror`) and resolve the existing ones.
35. Convert Spring's request-content errors to VALIDATION_FAILED (see ERRORS in ARCHITECTURE.md).
36. Run end-to-end tests (package `e2e`) separately from the normal tests, after them, with a smoke end-to-end test.
    Empty the database before each end-to-end test; end-to-end tests run one after another.
37. Add Micrometer Tracing (OpenTelemetry bridge, W3C traceparent): incoming traces are continued or created, and the
    trace id appears in every log line.
38. Create a unique X-Request-Id per request (a filter registered in configuration, kept as tracing baggage): in
    every log line, in the X-Request-Id response header and in the 500 body.
39. Add `spring-boot-starter-restclient` and forward both ids on outgoing HTTP calls: a MockServer test checks that a
    call made with a RestClient from the auto-configured builder carries traceparent (same trace id as the incoming
    request) and X-Request-Id.
40. Add compose.sonar.yaml: SonarQube Community Build + PostgreSQL, in its own Compose project (todo-sonar). Add the
    `./sonar up|down|status` script to start, stop and check it.
41. Add JaCoCo: coverage report from the normal tests, with TodoApplication excluded.
42. Add the sonar-maven-plugin and run the first analysis with the layer command.
43. Baseline review: go through the findings one rule at a time; rules change only with permission. Quality gate with
    "Coverage on New Code" = 100%.
44. Export the quality profile, quality gate and won't-fix decisions to sonarqube/ with `./sonar export`, add
    `./sonar restore` to recreate them on a fresh server, and commit them.
45. Make the project a template: its identity in .env (PROJECT_ID, PROJECT_GROUP_ID, PROJECT_CONTEXT_PATH,
    PROJECT_TITLE, PROJECT_DESCRIPTION), read by Maven, Compose and ./sonar; ./init-project for what cannot be a
    variable (groupId, artifactId, root Java package). TodoApplication becomes Application, the property prefix
    todo. becomes app., the local database is "app" and the SonarQube Compose project "sonarqube" (shared by every
    project made from the template). Applied to this project: technical name todo-app, package ...todoapp.

## Later
* Mutation testing (PIT): checks that tests fail when the code is changed on purpose, i.e. that coverage is meaningful.

## Out of scope
* User/Task entities, endpoints and business logic. Those are features with their own spec numbers.

## Verification
* From a clean clone, `./mvnw verify` passes.
* `docker compose up` + `./mvnw spring-boot:run` starts the app, applies the migrations, and serves Swagger UI under
  the context path.
