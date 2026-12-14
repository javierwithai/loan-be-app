# LOAN_APP-1: Tasks

How each translation task is done (WAY_OF_WORKING.md, tests first):
* Java and Kotlin compile side by side until task 11, so a task can translate a test while the class it tests is still Java.
* First the tests are translated and run against the Java class: they pass. They are reviewed and approved, and staged
  (`git add`), so the diff shows that only the language changed.
* Then the class is translated. The tests keep passing and coverage stays at 100%. The changes are neither staged nor
  committed, so you can check in the IDE that no test changed in meaning.
* A task that has no production class (2, 3 and 10) only translates tests.
* Every commit is `Change-Type: structural`: nothing the app does changes.

[x]1. Add Kotlin to the build next to Java: `kotlin-maven-plugin` with the `spring` and `jpa` compiler plugins, `kotlin-stdlib`, `kotlin-reflect`, the Jackson Kotlin module, `mockito-kotlin`, and the Kotlin compiler's `-Werror`. Nothing is translated: the 41 tests still pass. First check that the Kotlin version Spring Boot manages can target Java 25.
[x]2. Translate the test support: `TestcontainersConfiguration`, `DatabaseTest`, `MockServerConnection`, `MockServerExtension`, `MockServerTest`, `ExampleProperties`.
[x]3. Repository layer: translate `SmokeEntity`, `SmokeRepository` and their tests (`SmokeRepositoryTest`, `SmokeRollbackTest`, `MockServerSmokeTest`). `SmokeEntity` proves that the `jpa` and `spring` compiler plugins work.
[x]4. Controller, validator: translate `FieldViolation`, `ValidationException` and `ValidationExceptionTest`.
[x]5. Controller, errors: translate `ProblemCode`, `ApiExceptionHandler` and its three tests (`ApiExceptionHandlerTest`, `ApiExceptionHandlerFallbacksTest`, `RequestContentErrorsTest`). The `@Nullable` becomes `T?`.
[x]6. Controller, request id: translate `RequestIdFilter` and `RequestIdFilterTest`.
[x]7. Configuration: translate the six configuration classes and their tests (`ClockConfigurationTest`, `OpenApiConfigurationTest`, `PropertiesConfigurationTest`). `ApiDocsProperties` becomes a data class bound by its constructor.
[x]8. Translate `Application` (`Application.kt`) and `ApplicationTests`. JaCoCo excludes `Application` and `ApplicationKt`, Sonar's coverage exclusion becomes `**/Application.kt`, and `sonarqube/wontfix.json` points to `ApplicationTests.kt`.
[x]9. Translate `ArchitectureTest`. With permission (design, decision 1), `kotlin..` is added to the two rules that only allow `java..`. Delete the 14 `package-info.java`, moving into ARCHITECTURE.md any description it lacks (decision 2).
[x]10. Translate the end-to-end tests (package `e2e`, 8 files). They are written and approved, then run with `./mvnw verify -DskipUTs`: they have no skeleton or failing run.
[x]11. Remove Java from the build: the `maven-compiler-plugin` configuration, SpotBugs (plugin and `spotbugs-exclude.xml`) and the empty `src/main/java` and `src/test/java`. `find src -name '*.java'` prints nothing.
[x]12. Add detekt (command-line tool at a pinned version, run by `exec-maven-plugin` in `verify` after the tests), with all rules active in `detekt.yml`. Findings are fixed, or excluded with their reason and with your permission.
[x]13. Semgrep scans the `kotlin` and `javascript` rules: `./semgrep-rules` fetches them (checking that the pinned commit has a `kotlin` folder) and the scan uses `.semgrep-rules/kotlin`. No findings.
[x]14. SonarQube for Kotlin: `./sonar` creates, exports and restores the Kotlin profile (design, decision 4), and `./sonar export` updates `sonarqube/`. The analysis passes the quality gate. Findings are reviewed one at a time and rules change only with permission. If compiler-generated code lowers JaCoCo's coverage, it is excluded with a reason.
[x]15. Remove `./init-project`, the "Starting a new project from this template" section of README.md and the comments about it in `.env`, `pom.xml` and `application.properties`.
[x]16. Update the docs as Requirement 6 and the design say: STACK.md, CODE_QUALITY.md (including absent values as `T?`, decision 3), ARCHITECTURE.md, TESTING.md, README.md and AGENTS.md (also its stale "todo app" line).
[x]17. Last task: no TODO naming this ticket is left, `./mvnw verify` passes (normal tests, detekt, Semgrep, end-to-end tests), the SonarQube gate passes, and the ticket state is set to FINISHED.
