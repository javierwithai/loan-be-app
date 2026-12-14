# LOAN_APP-1: Design

A technical ticket: no new models, IN or OUT ports, endpoints, errors or authorization. Nothing the app does changes
(Requirement 2 of 1_spec.md). This design covers the build, how each kind of Java class is written in Kotlin, the
tests, the quality tools and the docs.

## Build (pom.xml)
* Maven and the Maven Wrapper stay. Spring Boot's parent keeps managing versions, Kotlin's among them.
* Sources move to `src/main/kotlin` and `src/test/kotlin`, same packages. The folders `src/main/java` and
  `src/test/java` disappear with their last file.
* `kotlin-maven-plugin`, with `compile` and `test-compile` before the Java phases, and these compiler plugins:
  * `spring` (all-open): Spring needs to subclass the classes it proxies (`@Configuration`, `@Transactional`...), and
    Kotlin classes are final by default.
  * `jpa` (no-arg), for future JPA entities (`@Entity`, `@Embeddable`, `@MappedSuperclass`). Entities are normal
    classes with `var` properties, never data classes (CODE_QUALITY.md, JPA entities, stays as it is).
* Dependencies: `kotlin-stdlib`, `kotlin-reflect` (Spring needs it to read Kotlin classes), the Jackson Kotlin module
  that matches the Jackson version Spring Boot manages, and `mockito-kotlin` (not managed by Spring Boot, so its version
  goes in a property, like the others).
* Target: `java.version` stays 25 and gives Kotlin its JVM target too. If the Kotlin version Spring Boot manages
  cannot target 25, we choose another stable version and say so in the commit.
* No warnings: the Kotlin compiler's `-Werror` (main and test code) replaces `-Xlint:all -Werror`. There is no Java
  left, so the `maven-compiler-plugin` configuration is removed.
* Unchanged: Surefire (normal tests, JaCoCo's agent and Mockito's agent), Failsafe (`**/e2e/**/*Test`, so the Kotlin
  test classes keep the `Test` suffix), the `properties-maven-plugin` that reads `.env`, and the `sonar-maven-plugin`.
* Entry point: `Application.kt` holds `@SpringBootApplication class Application` and `fun main` with
  `runApplication`. The compiler also produces `ApplicationKt`.
  * JaCoCo's exclusion becomes `**/Application.class` and `**/ApplicationKt.class`, and Sonar's coverage exclusion
    `**/Application.kt` (TESTING.md: the only exclusion is Application).

## Classes
| In Java | In Kotlin |
|---------|-----------|
| `record` (FieldViolation, ApiDocsProperties) | `data class`, same properties and nested enum. `@ConfigurationProperties` data classes bind through their constructor. |
| Class with a constructor check (ValidationException) | Class with the check in `init` using `require`, which throws the same `IllegalArgumentException`. The list is copied with `toList()`. |
| `@Nullable` (JSpecify) in ApiExceptionHandler | A nullable type (`T?`). |
| `Objects.requireNonNull` in constructors | Non-null types: the compiler rejects null. |
| `@SuppressWarnings("serial")` | Not needed. |
| Enum (ProblemCode) | Enum. |
| `@Configuration`, filter, `@RestControllerAdvice` | The same, opened by the `spring` plugin. |
| Javadoc | KDoc: `@param` stays, `{@code x}` becomes `` `x` ``, `<p>` becomes a blank line. |

Constructor injection is kept everywhere (ARCHITECTURE.md): primary constructors with `private val` properties.

## Tests
* Every test keeps its class name, its method name (the same camelCase names TESTING.md asks for) and what it checks.
  Only the language changes. The same 41 normal tests and the same end-to-end tests run.
* Mockito stays, written with `mockito-kotlin` (`mock()`, `whenever`, `any()`, `verify`), and `@MockitoBean` for slice
  tests. AssertJ stays, with its specific assertions (`hasSize`, `contains`...).
* Test helpers (Testcontainers configuration, MockServer extension, database cleanup extension, `SmokeEntity`,
  `ExampleProperties`) are translated in the same way. `SmokeEntity` is the one JPA entity: a normal class with `var`
  properties, made open and no-arg by the compiler plugins.
* The architecture test takes the root package from `Application::class.java.packageName`.

## Static analysis and quality
* **detekt** replaces SpotBugs (it analyses Kotlin source, not bytecode). It has no official Maven plugin, so, like
  Semgrep, it runs through `exec-maven-plugin` in `verify`, after the tests: the detekt command-line tool at a pinned
  version, with its configuration in `detekt.yml`. The configuration starts with all rules active, and each exclusion
  has its reason. `spotbugs-exclude.xml` and the SpotBugs plugin are removed; its exclusions that still make sense
  (constructor checks on exceptions, `toString` on beans) are not carried over: they were SpotBugs-specific.
* **Semgrep**: `./semgrep-rules` fetches `kotlin` and `javascript` instead of `java` and `javascript`, and the scan
  uses `.semgrep-rules/kotlin`. The pinned commit stays, if it has a `kotlin` folder.
* **JaCoCo** stays. If the Kotlin compiler's generated code (data class methods, `copy`, default arguments) shows up
  as uncovered, it is excluded with a reason in the pom; code written by us is never excluded.
* **SonarQube** analyses Kotlin with its Kotlin analyser (included in Community Build). The Kotlin sources are found
  through Maven's source roots. The server needs a Kotlin quality profile: see decision 4.
  * `sonarqube/wontfix.json` points to `ApplicationTests.kt`.
  * `./sonar` creates, exports and restores the profile for `kotlin` as well as `java`.

## Docs
Changed as Requirement 6 says, in the same ticket:
* STACK.md: language (Kotlin and its version, on Java 25), Mockito with mockito-kotlin, detekt, Semgrep's rules,
  Jackson Kotlin module. The note about the repository holding a webapp stays.
* CODE_QUALITY.md: records → data classes; `Objects.requireNonNull` → non-null types; Javadoc → KDoc; absent values
  (decision 3).
* ARCHITECTURE.md: "only JDK types and JDK annotations" in models (decision 1), any Java-specific wording, the
  content of the package descriptions (decision 2).
* TESTING.md: the Kotlin test style, mockito-kotlin.
* README.md: language, prerequisites unchanged, the "Starting a new project from this template" section removed.
* AGENTS.md: "(Java, Spring Boot, MySQL)" → Kotlin, and the stale "todo app" description.
* `./init-project` is deleted. `.env` keeps its variables (Maven reads them), but its comments no longer talk about
  running `./init-project`. The comments in `pom.xml` and `application.properties` that mention it are updated.

## Decisions that need your approval
1. **Architecture tests need two more allowed packages.** `modelsDependOnlyOnTheJdk` and
   `portsDependOnlyOnModelsAndTheJdk` only allow `java..`. Any Kotlin class depends on `kotlin..` (its standard
   library), so both tests fail unless `kotlin..` is allowed. That is a change to an existing test beyond translating
   it (the GOLDEN RULE). It would be that one added package in each, and ARCHITECTURE.md would say "only JDK and
   Kotlin standard library types". No other test changes in meaning.
2. **`package-info.java` has no Kotlin equivalent.** The 14 files only hold a description of each package. I'd delete
   them: ARCHITECTURE.md already describes every layer, and anything it lacks I'd move there. Side effect: the
   empty layer folders (e.g. `domain/authorization`) disappear until the first class goes in them. The architecture
   tests already accept empty packages.
3. **Absent values.** CODE_QUALITY.md says methods that may find nothing return `Optional`. In Kotlin the same idea is a
   nullable type (`Task?`), checked by the compiler. I'd change the rule to that and keep "collections are returned
   empty, never null".
4. **SonarQube profile.** The server only has the Java profile ("loan-app way", from "Sonar way comprehensive"). For
   Kotlin I'd create the same, extending the Kotlin "Sonar way", with no rules deactivated to begin with, and add it to
   `sonarqube/`. Rules are only deactivated after reviewing the first findings, one by one, with your permission.
