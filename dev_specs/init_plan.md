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
6. Create the Spring Boot main class in `com.javiermediavillavegas.todo`.
7. Add the web and test starters. Together they bring Jackson, SLF4J, JUnit (6, the version Spring Boot 4.2 ships)
   and Mockito.
8. Create `application.properties`: virtual threads enabled and the context path.
9. Create the profile property files: local and prod (dev/test only once those environments exist).
10. Add a context-load test that proves the app starts.
11. Create the package structure from ARCHITECTURE, with a `package-info.java` in each package.
12. Add ArchUnit tests:
    * the dependency rule
    * models use only the JDK
    * OpenAPI annotations only in controller
    * no cycles between services
13. Add Docker Compose with MySQL for local development.
14. Add local datasource properties pointing to the Compose MySQL.
15. Add Spring Data JPA and the MySQL driver. Set `ddl-auto=validate`.
16. Add Flyway with an initial baseline migration.
17. Check the app starts against local MySQL and Flyway applies the migrations.
18. Add TestContainers (JUnit + MySQL).
19. Set up a shared MySQL container per test suite, with migrations run once and `@ServiceConnection`.
20. Create the test-only smoke table, entity and repository.
21. Add the smoke test: save the entity and read it back, rolling back with a transaction.
22. Add a test proving the rollback isolates DB tests from each other.
23. Configure JUnit: non-DB tests in parallel, DB tests sequentially.
24. Add a `Clock` bean (UTC) in configuration, with a fixed-clock unit test.
25. Add the `@ConfigurationProperties` record pattern, with one example and a binding test.
26. Add springdoc OpenAPI: scan only the controller package, disabled in prod.
27. Add the `@RestControllerAdvice` with the error format (see ERRORS in ARCHITECTURE.md), tested with `@WebMvcTest`.
28. Add a `@WebMvcTest` slice test that proves the controller test setup works. Covered by step 27.
29. Check Swagger UI and `/v3/api-docs` respond under the context path, and are off with the prod profile.
30. Run `./mvnw verify` from a clean clone, and update the docs (e.g. how to start the local DB).
31. Add the MockServer test dependencies (TestContainers module + client).
32. Add the shared MockServer container and `@MockServerTest` (exclusive lock + reset before each test).
33. Add the MockServer smoke test: record a request -> response, make that request and verify the response.
34. Make compiler warnings fail the build (`-Xlint:all,-processing` + `-Werror`) and resolve the existing ones.
35. Convert Spring's request-content errors to VALIDATION_FAILED (see ERRORS in ARCHITECTURE.md).
36. Run end-to-end tests (package `e2e`) separately from the normal tests, after them, with a smoke end-to-end test.
37. Add Micrometer Tracing (OpenTelemetry bridge, W3C traceparent): incoming traces are continued or created, and the
    trace id appears in every log line.
38. Create a unique X-Request-Id per request: in the request context, in every log line, in the X-Request-Id response
    header and in the 500 body.
39. Forward both ids on outgoing HTTP calls: a MockServer test checks that a call made with a RestClient from the
    auto-configured builder carries traceparent (same trace id as the incoming request) and X-Request-Id.
40. Add compose.sonar.yaml: SonarQube Community Build + PostgreSQL, in its own Compose project (todo-sonar).
41. Add JaCoCo: coverage report from the normal tests, with TodoApplication excluded.
42. Add the sonar-maven-plugin and run the first analysis with the layer command.
43. Baseline review: go through the findings one rule at a time; rules change only with permission. Quality gate with
    "Coverage on New Code" = 100%.
44. Export the quality profile and the quality gate conditions to sonar/, with a restore script, and commit them.

## Later
* Mutation testing (PIT): checks that tests fail when the code is changed on purpose, i.e. that coverage is meaningful.

## Out of scope
* User/Task entities, endpoints and business logic. Those are features with their own spec numbers.

## Verification
* From a clean clone, `./mvnw verify` passes.
* `docker compose up` + `./mvnw spring-boot:run` starts the app, applies the migrations, and serves Swagger UI under
  the context path.
