* I want my app to have an hexagonal architecture.

APP STRUCTURE
* root (it doesn't have to be called "root". It will just the top level package)
  * controller
    * validator
    * dto
    * adapter
  * domain
    * model
    * exception
    * services
      within this package goes the services implementations.
      * inports (interface definition)
      * outports (interface definition)
    * authorization
      within this package go the components with the authorization rules that are injected into the services.
    * validators
      within this package go the validators: the rules about the models' values, one validator per model.
  * configuration
  * repository
    * repository A
      * dto
      * entity (only for repositories backed by a database)
      * adapter
  * shared

ADAPTERS
* Adapters are the components inside controllers or repositories that do the mapping between their objects
  (dto, entity) and models, in both directions.
* Controllers and repositories themselves are not adapters.

CONTROLLERS
* They are the bridge with the outside world.
* They receive the incoming request, validate it, convert to a model. Then, they receive the output from the service,
  create an HTTP response and send it.
* dto inside controller allow us to read what is coming from the outside.
* adapter inside controller converts dto -> model and model -> dto.
* validator inside controller holds the validation components that check the request can be read: the required
  fields, headers and parameters are present (wrong types and unreadable bodies are already detected by Spring). It
  runs before the adapter converts the request to a model.
* Every rule about the values themselves (not blank, lengths, formats, uniqueness...) belongs to the domain (see
  DOMAIN), so it holds wherever the domain is called from (an HTTP request, a message, a scheduled job...).
* A single @RestControllerAdvice in the controller package maps exceptions (validation failures and domain exceptions)
  to HTTP responses.

DOMAIN
  MODELS
  * They represent the entities of our app. They are completely decoupled of any kind of Framework. Only JDK types and
    JDK annotations are allowed here. No Spring, JPA, Jackson or any other framework.
  * Models contain no validation logic and do not depend on validators: the services validate the values (see
    VALIDATORS) before creating a model.
  * Null checks in constructors (Objects.requireNonNull, docs/CODE_QUALITY.md) are not validation: they catch
    programming errors, not business rules, and stay in the models.

  VALIDATORS
  * One validator per model, in domain/validators (e.g. UserValidator). It holds every rule about that model's values
    (not blank, lengths, formats...), so validation logic is never spread across the domain.
  * It checks every value and reports all the problems at once: it throws a single domain exception listing them in
    domain terms (which property, what is wrong).
  * It only needs the values it receives: no dependencies, no repositories.
  * A service always calls the model's validator before creating the model (e.g. UserValidator.validate(name,
    surname), then new User(...)). That is what makes the rules hold wherever the domain is called from: every service
    that creates a model validates it first.
  * Rules that need more than the values themselves (uniqueness, current state, permissions) are checked by the
    services, which can use OUT ports (see AUTHORIZATION for permissions).
  
  SERVICES
  * Services are at the core of that architecture and they implement the business logic of the app. No other component
    can implement the business logic, except the authorization components in domain/authorization, which the
    services use.
  * Services can use Spring annotations (e.g. @Service, @Transactional). The transaction boundary is defined in the
    services.
  * They have IN port and OUT ports.
    * IN ports defines the interface they provide to be used.
    * OUT ports defines the interface the dependencies must fulfill in order to be used.
    * Both ports will have just one input parameter object and one output object that will hold all the necessary data. These objects (in and out objects can be defined in the very same interface that defines the port).
    * These in and out objects are domain types: plain records built only from models and JDK types, with no framework
      annotations.
    * Objects coming to services, via IN ports or via OUT ports, must be models. Ports are just interfaces, so it is the
      responsibility of the adapters (inside controllers and repositories) to convert their objects to models.
  * Services can use other services via their interfaces. In this particular scenario, it is not necessary to create an 
    OUT port to use that service from another service. We just use the IN port interface.
  * Services using other services must not create cycles.

CONFIGURATION
* Configuration classes are the way we create component or services and compose them when it is not possible to be 
  done via annotations.
* Application properties are bound into typed @ConfigurationProperties records in the configuration package and passed
  to the components through their constructors. Components do not read properties themselves (no @Value).

REPOSITORY
* They access the database or external services (e.g. an external REST service).
* For each of the repositories, we put it in its own directory. Also, if it needs prepare output data to be sent, via parameters, body or headers, we favor creating DTOs for those things via separate components. Those components are the adapters.
* JPA entities live in the entity package of their repository. They never leave the repository.
* Repositories that call HTTP services use Spring's RestClient, built in the configuration package from Spring's
  auto-configured builder and passed to the repository through its constructor.
  * Building it from that builder is also what forwards the trace and request ids automatically (see TRACING).
  * Each external service has its own property record: app.clients.<service>.base-url, connect-timeout and
    read-timeout. Timeouts are required (no infinite default).
  * In tests, the base URL points at MockServer and the read timeout is short.
* How HTTP failures (error responses, timeouts, unexpected bodies...) become domain errors is decided by each
  repository. HTTP details (status codes, client exceptions) never leak past the repository.

SHARED
* Any other component that is not business logic, doesn't fit in any of the other concepts and can be used from all the other places.

DEPENDENCIES
* We favor composition of objects via injection of dependencies using the Spring framework.
* Dependency rule:
  * controller -> domain
  * repository -> domain
  * domain never depends on controller, repository or configuration.
  * models depend only on the JDK.
  * configuration -> anything.
  * shared can be used by all the others and does not depend on any of them.
* Creation of services or functional components is preferably done via annotations (e.g. @Service, @Component). If for
  some reason it is better to do it in configuration files, we do it there.
* Configuration of components should be done via the application properties files.
* The app has to be testable. Meaning, avoid placing in services or components indeterministic components that cannot
  be replaced at test time. For example, instead of 
    ```
    LocalDateTime.now()
    ```
  in the middle of a function, that component should have a dependency to get the current date and time. Then, in tests, 
  that component can be changed by a component that retrieves a fixed date.
  * For the current date and time we use an injected java.time.Clock (Clock.fixed(...) in tests).
  * The same applies to anything else indeterministic (e.g. ID/UUID generation, randomness): it comes from an injected
    dependency.

TESTS
* Non-database tests have to be independent of one another so that the way they are run does not interfere with the
  results. We want to be able to run them in parallel.
  * Tests that share a mock (e.g. a @MockitoBean of a slice test) are not independent in parallel: one test's stubbing
    can answer another's call. Their class runs its tests one after another (@Execution(ExecutionMode.SAME_THREAD)).
* Database tests have to be independent of one another (no interference), but they can run sequentially so that each
  test can use a transaction to roll back its modifications.
  * Migrations run just once per suite.
  * If possible, the data setup is reused for the whole suite.

* Every functionality we implement has to
  * pass all the tests we already had in place.
  * never change an existing test without permission (see the GOLDEN RULE in CODE_QUALITY.md).
  * adds new tests that test the functionality we are currently implementing.

* We favor unit tests where we test components or services in isolation. Meaning
  * we inject mocks of their dependencies.
  * then, globally or for each test, we change the behavior of those dependencies to return exactly what we want.
  * then, we check that what we expect is what we got.

* Controllers are tested with @WebMvcTest slice tests, mocking the IN ports.

* When a feature is finished, it gets end-to-end tests: one per use case.
  * They go through the whole app: an HTTP request -> controller -> service -> repository -> the TestContainers MySQL,
    with MockServer for external services. They check the response and, where relevant, the database.
  * They cover the happy path and the most important error. The detailed cases stay in the layer tests.
  * Why: the layer tests mock the layer below, so only these tests check that the layers fit together.
  * They live in their own package (<root package>.e2e), separate from the other tests.
  * The other tests can be run without them, and they can be run without the other tests (see README.md).
  * They cannot roll back: the app handles each request in its own transaction. Instead, before each end-to-end test,
    everything it uses is cleaned: the database tables are emptied (except Flyway's schema history), MockServer is
    reset (expectations and recorded requests) and, if they are used in the future, queues and topics are deleted.
    Anything that cannot be cleaned is restarted clean.
  * Because they share that cleanup, end-to-end tests run one after another.

* The architecture rules (package structure, dependency rule, framework-free models, OpenAPI annotations only in
  controller) are enforced with ArchUnit tests.

* For repositories, we have to do tests with TestContainers instead of unit tests. Meaning, we have to start a 
  MySQL container and use the actual MySQL for the tests. We have to go through and test all the possible important
  situations. 
  * For example, when you get all the tasks from the database given a user id some of the things that cannot be missing
    * database is empty
    * database is not empty, but the user has not tasks.
    * the user has tasks, but only 1 and no other user has tasks.
    * the user has tasks, but only 1 and other users have tasks.
    * the user has 2 or more tasks but no other user has.
    * the user has 2 or more tasks but other users have as well.
  * Limit cases (like 0 or 1) are a hard rule. Beyond that, it depends on the context: sometimes it is useful to test
    with 2, sometimes 3 is more relevant, sometimes both.

* For repositories that call external services, we perform tests using the mockserver. We try all the usual suspects.
  * Ok response.
  * Error response (usual ones).
  * Timeout.
  * Response shape that doesn't match the expected shape.
    * Within this one, there could be: missing fields, extra fields, expected fields but with wrong type...
  * Service unreachable (nothing listening: connection refused).
  * Body that is not JSON at all, or empty.
  * The request we send: method, path, query parameters, headers and body are the expected ones.
* MockServer runs as a TestContainers container, one shared by the whole suite.
* MockServer tests use @MockServerTest: it holds an exclusive lock and resets MockServer before each test, so they run
  one after another (they may still overlap with the other tests).

DOCUMENTATION
* We only create documentation for the controllers.
* It is generated automatically at runtime by springdoc OpenAPI from the controllers' code.
* Where it goes:
  * The OpenAPI spec is served by the running app at /v3/api-docs. For now, nothing is stored in the repository.
  * Swagger UI, the web page where we can see and execute the endpoints, is served at /swagger-ui.html.
* OpenAPI annotations (@Tag, @Operation, @ApiResponse, @Schema) are only allowed in the controller package
  (controllers and controller/dto).
* Every endpoint documents all its possible responses, including the error ones produced by the validators and the
  @RestControllerAdvice.
* Configuration is done via the application properties files:
  * Only the controller package is scanned: springdoc.packages-to-scan=<root>.controller
  * Swagger UI and the API docs are enabled locally and in dev/test environments, and disabled in production
    (springdoc.swagger-ui.enabled=false and springdoc.api-docs.enabled=false in the production properties).

ROUTE DEFINITION
* We must follow a RESTful approach.
* Root path
  * It is set once in the application properties via server.servlet.context-path. Controllers do not repeat it.
  * Everything the app serves (Swagger UI and the API docs included) lives under it.
* Version
  * Paths will always have after the root path the version path which has the form "v<number>" (e.g. v1).
  * The version only goes up on breaking changes (e.g. removing or renaming a field, or changing its meaning).
    Adding optional fields or new endpoints does not change it.
  * When a new version is introduced, the previous one keeps working until callers have migrated. Then, it is removed.
  * Each controller declares the version and the resource, e.g. @RequestMapping("/v1/tasks").
* Path segments are lowercase kebab-case.
* Resources
  * Resources are plural nouns, with no verbs: /v1/tasks
  * A single item is addressed by its id in the path: /v1/tasks/{taskId}
  * Filtering, sorting and pagination use query parameters: /v1/tasks?status=done
  * User-owned resources carry the user id in the path: /v1/users/{userId}/tasks
    {userId} is the user being acted on. The user performing the request comes in the Requesting-User-Id header, and
    the service checks that they have permission for the operation (see AUTHORIZATION).
* Methods
  * GET reads and never changes anything.
  * POST creates and returns 201 with a Location header.
  * PUT replaces the whole item.
  * PATCH updates part of it.
  * DELETE removes it and returns 204.
* Status codes
  * 200 for a successful read or update.
  * 400 when validation fails.
  * 403 when the requesting user is not allowed to perform the operation.
  * 404 when the item does not exist.
  * 409 when a request conflicts with business rules or the item's current state.
  * Error bodies use our own failure format, produced by the @RestControllerAdvice (see ERRORS).

AUTHORIZATION
* This service does not authenticate users (the gateway does), but it does check authorization: that the requesting
  user has the permissions to perform the operation they want to do.
* Requesting user
  * The user performing the request comes in the Requesting-User-Id header, filled in by the gateway.
  * If the header is missing or not a valid id, the request is rejected with 400 VALIDATION_FAILED: presence and type
    are checked by Spring and converted by the advice; any other rule about its value belongs to the domain.
  * The controller passes the id to the service inside the IN port's input object.
* Target user
  * The {userId} in the path is the user being acted on.
* Where the check lives
  * Authorization is checked in the services, as plain code (no Spring Security).
  * When it fails, the service throws a domain exception, which the @RestControllerAdvice maps to 403.
* Permission data
  * Simple checks (e.g. requesting user == target user) are written directly in the service.
  * Complex checks
    * If the checks are complex but static (or it is not explicitly said that they have to go to the database), we
      create a new component with the authorization rules and inject it into the service. This component lives in
      domain/authorization.
    * Only when the permissions have to be changed dynamically (e.g. by external users), the rules are defined in the
      ticket's spec.md and the permission data is obtained through OUT ports.

ERRORS
* Format
  * Error bodies follow Problem Details (RFC 9457), using Spring's ProblemDetail, served as application/problem+json.
  * "type" is left out, which RFC 9457 defines as "about:blank" (Spring does the same for its own errors).
  * "code" is a single specific code from the ProblemCode enum (e.g. VALIDATION_FAILED, USER_ALREADY_EXISTS). Each
    value of the enum carries its HTTP status: the status is the general category and the code is the precise reason.
  * "detail" is for humans and may change. Clients must not rely on it.
* Validation errors (400)
  * code: VALIDATION_FAILED, with an "errors" list that reports all the problems at once, not only the first one.
  * Each entry has
    * "field": the name as the client sent it (a JSON property or path such as items[0].quantity, a query parameter, a
      path variable, or a header such as Requesting-User-Id), or <body> for the request body as a whole.
    * "code": from an enum (e.g. REQUIRED, INVALID, MALFORMED).
    * "message": for humans.
  * Two sources produce them, in the same format:
    * The controller, for a request that cannot be read: its validators (a missing field, header or parameter) throw a
      ValidationException (controller/validator) with that list, and Spring detects wrong types and unreadable
      bodies.
    * The domain, for a value that breaks a business rule (e.g. a blank name): a domain exception lists the problems
      in domain terms, and the advice maps it to VALIDATION_FAILED, translating each property to the field name the
      client sent.
  * Each layer reports all its own problems at once. A request with problems of both kinds gets the controller's
    first: a client that sends a missing name and a blank surname learns about the surname on the next attempt.
* Who knows what
  * Domain exceptions carry business information (e.g. the limit, the user id) but no HTTP information.
  * ProblemCode lives in the controller package. The single @RestControllerAdvice maps each exception to a code and
    a status, and builds the detail from the exception's data.
  * New error cases (e.g. 403, 404, 409) are added by the features that need them: their domain exception, their
    handler in the advice and their ProblemCode value.
* Problems with the content of the request detected by Spring before our validators run (a missing header or query
  parameter, a value of the wrong type, a missing or unreadable body) are converted by the advice to
  VALIDATION_FAILED, in the same format as our validators' errors.
* Spring's other request errors (unknown route 404, wrong HTTP method 405, unsupported content type 415...) keep
  Spring's Problem Details with no "code": a "code" means it is one of our app's errors.
* Unexpected errors
  * Any unhandled exception becomes a 500 with code INTERNAL_ERROR and a generic detail.
  * The body never contains the exception's message or stack trace.
  * The full exception is logged at ERROR level.
  * The body includes "requestId" (see TRACING), so a caller can quote it and we can find the log line.

TRACING
* Trace id
  * If a request comes with a traceparent header (W3C Trace Context), its trace is continued. Otherwise a new trace
    with a unique trace id is started.
* Request id
  * A unique request id (UUID) is created for every request, even if the caller sends one.
  * It is returned in the X-Request-Id response header.
* Forwarding
  * Both ids are always forwarded on outgoing calls: traceparent and X-Request-Id headers to external HTTP services,
    and as message headers to queues and topics when we have them.
  * The request id also travels in the standard W3C baggage header (baggage: X-Request-Id=<id>), added by tracing
    together with X-Request-Id.
  * Database statements do not carry them (not worth the cost: it would defeat prepared-statement caching).
* Where they live
  * Both ids live in the request's context: kept per thread, and carried over by Spring's context propagation if work
    changes thread.
  * They are never passed as method parameters nor stored in models.
