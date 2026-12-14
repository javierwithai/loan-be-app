This is going to be a Backend service.

The webapp is a separate project, with its own repository, tickets and docs. It talks to this service only through its
HTTP API, documented by the OpenAPI spec that this service serves at /v3/api-docs.

* Language: Kotlin (the latest stable version that Spring Boot supports), on Java 25 (LTS).
  * The Kotlin compiler plugins `spring` (opens the classes Spring proxies) and `jpa` (no-arg constructor for entities)
    are on. Any compiler warning fails the build.
* Programming style: imperative, blocking. virtual threads must be used instead of platform threads when possible.

* Dependency and project management: Maven
  * The project includes the Maven Wrapper (mvnw), so Maven does not need to be installed.
* This is a Spring Boot app (latest stable version).
  * Controllers can be defined statically.
  * Centralize shared dependency versions in <dependencyManagement>. Inherit them from a parent POM or import a BOM for 
    a framework or library family. In module POMs, declare the dependencies each module uses and omit <version> when 
    it’s already managed.
    
* Security: authentication is not done by this service. It belongs to a separate service (e.g. an API gateway) in
  front of it. This service trusts the caller identity that the gateway passes along in the Requesting-User-Id header.
  Authentication is not done here, but authorization is: this service checks that the requesting user has permission
  for each operation.

* Database: Mysql
  * Access: Spring Data JPA (Hibernate).
  * The project provides a Docker Compose file to start a MySQL container for local development.
  * We do not build a Docker image for the service itself. It runs from the IDE or via Maven.
* Schema management: Flyway
  * On startup (from the IDE or Maven), Flyway checks the database's schema history and applies any pending migrations.

* Validation and errors
  * Input is validated by our own validation components, not Bean Validation annotations.
  * Reading the request (missing fields, headers or parameters) is checked in the controller; every rule about the
    values (not blank, lengths, formats...) in the domain, so it holds wherever the domain is called from (see
    ARCHITECTURE.md).
  * Presence and type (missing required values, wrong types, unreadable body) are checked by Spring and converted to
    the same failure format (see ERRORS in ARCHITECTURE.md).
  * When validation fails, those components produce our own custom failure responses, in the Problem Details format
    (RFC 9457). See ERRORS in ARCHITECTURE.md.
  * HTTP responses use the matching HTTP error status code.

* API documentation: springdoc OpenAPI (OpenAPI spec + Swagger UI).

* Tests: JUnit
* Containers for tests: TestContainers
* Repository tests that call external HTTP services: Mockserver (mock-server.com), run with TestContainers
* Mocks: Mockito, used from Kotlin with mockito-kotlin
* Assertions: AssertJ
* No AOP
  * Meaning: we don't write our own aspects. Spring's built-in proxy-based annotations (e.g. @Transactional) are fine.
* Container technology: Docker
* JSON: Jackson, with its Kotlin module
* HTTP client (repositories calling external services): Spring RestClient
* Logging: SLF4J
* Tracing: Micrometer Tracing with the OpenTelemetry bridge, using W3C Trace Context (the traceparent header). Traces
  are not sent to any tracing backend for now: only the ids and their propagation are needed.
* Code quality: SonarQube (Community Build) as a local server with PostgreSQL, in compose.sonar.yaml (its own Compose
  project, "sonarqube", shared by every project made from this template), started and stopped by the developer.
  Analysis through the sonar-maven-plugin.
  * Coverage: JaCoCo.
  * Optional: SonarQube for IDE (IntelliJ), in connected mode with the local server.
* Static analysis, in `./mvnw verify`, after the tests:
  * detekt on `src/main`, with all its rules active. It has no Maven plugin, so its command-line tool (pinned version)
    is downloaded into `target/` and run through exec-maven-plugin. Its configuration, and the exclusions, each with
    its reason, are in `detekt.yml`.
  * Semgrep, run from its pinned Docker image through exec-maven-plugin, on `src/main` with the public `kotlin` and
    `javascript` rules of `semgrep/semgrep-rules`, pinned to one commit. The rules are downloaded by `./semgrep-rules`
    into `.semgrep-rules/`, which git ignores: their licence forbids redistributing them. Exclusions go in
    `.semgrepignore`, each with its reason.


* Favor already available annotations and implementations over custom code.
* Favor well-known and well-established libraries over custom code.