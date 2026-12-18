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
* Enum values are sent by their name. A number is rejected.
* A single @RestControllerAdvice in the controller package maps exceptions (validation failures and domain exceptions)
  to HTTP responses.
* One controller per endpoint (e.g. CreateTaskController), each with only the use case, validator and adapter it
  needs. They share the path of their resource and the documentation tag through constants. A controller with all the
  endpoints of a resource grew to eight dependencies, and every new endpoint changed the tests of the others.

DOMAIN
  MODELS
  * They represent the entities of our app. They are completely decoupled of any kind of Framework. Only JDK and Kotlin
    standard library types (and their annotations, including the ones the Kotlin compiler adds for non-null and nullable
    types) and the domain exceptions are allowed here. No Spring, JPA, Jackson or any other framework.
  * Models contain no validation logic and do not depend on validators: the services validate the values (see
    VALIDATORS) before creating a model.
  * The non-null types of the models' properties (docs/CODE_QUALITY.md) are not validation: they catch programming
    errors, not business rules.

  VALIDATORS
  * One validator per model, in domain/validators (e.g. UserValidator). It holds every rule about that model's values
    (not blank, lengths, formats...), so validation logic is never spread across the domain.
  * It checks every value and reports all the problems at once: it throws a single domain exception listing them in
    domain terms (which property, what is wrong).
  * It only needs the values it receives: no dependencies, no repositories.
  * The values of a model travel in one object (e.g. TaskValues), not as a long list of parameters: several
    numbers of the same type are easy to swap.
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
  * Database connections are fetched lazily (spring.datasource.connection-fetch=lazy): a transaction takes one only
    when it runs its first statement, so requests refused before that cost no connection.
  * They have IN port and OUT ports.
    * IN ports defines the interface they provide to be used.
    * OUT ports defines the interface the dependencies must fulfill in order to be used.
    * Both ports will have just one input parameter object and one output object that will hold all the necessary data. These objects (in and out objects can be defined in the very same interface that defines the port).
    * These in and out objects are domain types: plain data classes built only from models and JDK or Kotlin standard library types, with no framework
      annotations.
    * Objects coming to services, via IN ports or via OUT ports, must be models. Ports are just interfaces, so it is the
      responsibility of the adapters (inside controllers and repositories) to convert their objects to models.
  * Services can use other services via their interfaces. In this particular scenario, it is not necessary to create an 
    OUT port to use that service from another service. We just use the IN port interface.
  * Services using other services must not create cycles.
  * The one exception to using services via their interfaces is IdempotencyComponent, a concrete class: the facade of
    everything about a request key (its validator, the check that it was not used and the mark that it was). An
    operation that is done once for each key uses it in this order: it authorizes, validates the key and its own values
    together (it joins the problems of the two validators into one ValidationFailedException), asks
    requireNotPerformed, does the operation, calls markPerformed and logs. The mark joins the operation's transaction
    (MANDATORY), and the primary key of the keys table refuses a duplicate sent by a simultaneous request: its exception
    rolls back everything, the operation included. Only changes inside the database are undone, so an operation that
    calls something outside it (e.g. a payment provider) needs its own answer.
  * One service per use case, that is, one class per IN port (e.g. CreateTaskService), each with only the
    dependencies it needs. A service for all the use cases of a model grew to eight dependencies.

CONFIGURATION
* Configuration classes are the way we create component or services and compose them when it is not possible to be 
  done via annotations.
* Application properties are bound into typed @ConfigurationProperties data classes in the configuration package and passed
  to the components through their constructors. Components do not read properties themselves (no @Value).

REPOSITORY
* They access the database or external services (e.g. an external REST service).
* For each of the repositories, we put it in its own directory. Also, if it needs prepare output data to be sent, via parameters, body or headers, we favor creating DTOs for those things via separate components. Those components are the adapters.
* JPA entities live in the entity package of their repository. They never leave the repository.
* When the database refuses a row for a reason the domain knows (e.g. a duplicate code), the repository throws the
  domain exception for it, so two requests doing the same thing at once end with one success and one clean error.
* A change of state that two requests could make at once (e.g. completing a task) is a single conditional statement in
  the database (update ... where status = 'ACTIVE') whose result says whether it changed anything.
* Repositories that call HTTP services use Spring's RestClient, built in the configuration package from Spring's
  auto-configured builder and passed to the repository through its constructor.
  * Building it from that builder is also what forwards the trace and request ids automatically (see TRACING).
  * Each external service has its own property class: app.clients.<service>.base-url, connect-timeout and
    read-timeout. Timeouts are required (no infinite default).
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
  * models depend only on the JDK, Kotlin's standard library and the domain exceptions.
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
  * A POST that must not be done twice carries a required Idempotency-Key header (a text of up to 64 characters, made up
    by the caller). A key that an operation already used is answered 409 OPERATION_ALREADY_PERFORMED.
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
  * Reading public data needs no identity at all.
* Target user
  * The {userId} in the path is the user being acted on.
* Where the check lives
  * Authorization is checked in the services, as plain code (no Spring Security).
  * A service checks the permission before anything else. When it fails, it throws a domain exception, which the
    @RestControllerAdvice maps to 403.
* Permission data
  * Authorization rules, simple ones included (e.g. requesting user == target user), live in components in
    domain/authorization, which are injected into the services. This keeps them in one place, shared among services.
  * The domain does not read properties: a component that needs them (e.g. the ids of who has a permission) is created
    by a configuration class from the typed properties.
  * Only when the permissions have to be changed dynamically (e.g. by external users), the rules are defined in the
    ticket's 1_spec.md and the permission data is obtained through OUT ports.

ERRORS
* Format
  * Error bodies follow Problem Details (RFC 9457), using Spring's ProblemDetail, served as application/problem+json.
  * "type" is left out, which RFC 9457 defines as "about:blank" (Spring does the same for its own errors).
  * "code" is a single specific code from the ProblemCode enum (e.g. VALIDATION_FAILED, USER_ALREADY_EXISTS). Each
    value of the enum carries its HTTP status: the status is the general category and the code is the precise reason.
  * "detail" is a sentence a user can read as it is: it says what happened in a person's words and never names an API
    field or a technical term. It may change: clients decide by "code", never by "detail".
* Validation errors (400)
  * code: VALIDATION_FAILED, with an "errors" list that reports all the problems at once, not only the first one.
  * Each entry has
    * "field": the name as the client sent it (a JSON property or path such as items[0].quantity, a query parameter, a
      path variable, or a header such as Requesting-User-Id), or <body> for the request body as a whole.
    * "code": the rule that failed, from the FieldViolation.Code enum, which is the list of them. A code names the kind of
      rule, so it is reused (OUT_OF_RANGE for any range).
    * "params": the rule's limits in API units, e.g. {"min": 1, "max": 100}. It is left out when the rule has none. A
      client can word the error itself, or translate it, from "code" and "params".
    * "message": a sentence a user can read as it is, in English, e.g. "The title must have at most 100 characters."
      It calls fields what a person calls them and shows limits in a person's units.
  * Two sources produce them, in the same format:
    * The controller, for a request that cannot be read: its validators (a missing field, header or parameter) throw a
      ValidationException (controller/validator) with that list, and Spring detects wrong types and unreadable
      bodies.
    * The domain, for a value that breaks a business rule (e.g. a blank name): a domain exception lists the problems
      in domain terms, and the advice maps it to VALIDATION_FAILED, translating each property to the field name the
      client sent. A problem of the domain is a ViolationRule and its params, never a sentence: the words are
      presentation, so they are written in the controller (ViolationMessages), where the labels of the fields and the
      units of the screens live.
  * The request key is about the request itself, so its problems (REQUIRED, BLANK, TOO_LONG) are named by the header
    Idempotency-Key and have the same sentences whatever the subject, like the fields that start with Requesting-.
  * Every problem says what it is about (its subject: a task, a project...), and the words for a field are
    chosen by subject and field, so two resources can both have a "name". All resources are treated the same: no subject
    is the default.
  * A new rule adds its ViolationRule (and the FieldViolation.Code with the same name), says in its documentation which
    params it has, and gets its sentence in ViolationMessages with a test.
  * Each layer reports all its own problems at once. A request with problems of both kinds gets the controller's
    first: a client that sends a missing name and a blank surname learns about the surname on the next attempt.
* Notices (successful answers)
  * A successful answer can tell the user something about the result that they could not guess, in a "notices" list
    that is always there and empty when there is nothing to say.
  * Each entry has the shape of an entry of "errors": "code" (what it is about),
    "params" (the values the sentence is made of) and "message" (a sentence to show as it is). The domain only carries
    the facts; the sentence is written in the controller, like the messages of "errors".
* Who knows what
  * Domain exceptions carry business information (e.g. the limit, the user id) but no HTTP information.
  * ProblemCode lives in the controller package. The single @RestControllerAdvice maps each exception to a code and
    a status, and builds the detail from the exception's data.
  * The domain exceptions the controller answers share a sealed base, DomainException, and the advice handles it with
    one exhaustive "when": a new domain exception without an answer does not compile.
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

LOGGING
* The levels and what may be written are in CODE_QUALITY.md. This is where each line is written and how.
* What was asked and done is INFO, what was refused is WARN, what failed is ERROR. A refusal and a failure always
  write a line.
* Endpoint calls
  * One INFO line per call under /v1, when it has been answered: method, path, status, duration and requesting user.
    Calls that reach no endpoint (unknown path, wrong method) are logged too.
  * RequestLogFilter (controller) writes it, registered in configuration for /v1/* after the request id filter. A new
    endpoint is logged without doing anything, and controllers never log their own calls.
  * The query string and the bodies are never written.
  * The requesting user is always written through requestingUserForLog (controller): the number of the header, "none"
    without it, "invalid" otherwise. The same goes for any other line written from a request: what the caller sends is
    never written as it comes.
    ```
    GET /app/v1/tasks answered 200 in 12 ms, user 1
    ```
* Business decisions: changes that are made
  * The service of the use case logs it at INFO, after the change is made. A change that is refused or fails does not
    get this line: it gets the one of the refusal or of the failure (below).
  * The line says what, which one (id and name), what happened and who:
    ```
    LOG.info("Task {} ({}) created by user {}", task.id, task.title, input.requestingUserId)
    ```
  * Reading and listing decide nothing: their services do not log.
* Business decisions: refusals
  * Services and validators do not log a refusal: they throw a DomainException.
  * The @RestControllerAdvice logs it, once, at WARN, when it answers it: what was asked (method and path), the
    ProblemCode, ids or field names (never the values sent) and the requesting user.
    ```
    Refused PATCH /app/v1/tasks/99: TASK_NOT_FOUND, task 99, user 1
    ```
  * A new domain exception adds its branch to refusalForLog in the advice. Without it the code does not compile.
  * A request that cannot be read (a missing field or header, a wrong type) is refused too: the advice logs it at WARN,
    with the names of the fields.
  * A caller of the domain that is not HTTP (e.g. a scheduled job) does not pass through the advice: it logs its own
    refusals and failures, in the same way.
* Failures
  * An unexpected error is logged once, at ERROR, by the @RestControllerAdvice, with what was asked (method and path),
    the requesting user and the exception as the last argument.
