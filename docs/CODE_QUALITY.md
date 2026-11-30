What the code looks like: anything you can check by reading the code. How we produce or change it (branches, commits,
order of work, refactoring) is in WAY_OF_WORKING.md.

# GOLDEN RULE
* The GOLDEN rule, something you must respect above everything else. There is no rule more important than this one:
  Never change an existing test (failing or not) without asking for permission first. You will tell also why you need
  to change it. A test may only change when the requirement it covers changes (with permission only).
* Changing a test means: editing, renaming, moving or deleting it, changing its annotations, or changing shared test
  code (test helpers, test configuration, test resources such as test-only migrations).
* The same applies to the SonarQube rules (the quality profile), the quality gates and the JaCoCo configuration (e.g.
  coverage exclusions): none of them changes without asking for permission first, explaining why.

# OTHER
* Maintain high code quality throughout development.
* Prefer meaningful names for variables and functions. For example, if you are going to represent the age of something
  in a variable, instead of writing `Integer v = 5;` you should write `Integer age = 5;`.
* Use meaningful test names that describe behavior (e.g., "sumsTwoPositiveNumbers").
* Make test failures clear and informative.

# TESTS
* We aim at 100% real coverage: all the code tested in a meaningful way, lines and branches.
  * Enforced by the SonarQube quality gate ("Coverage on New Code" = 100%).
  * Measured with the normal tests only, so end-to-end tests cannot make up for missing layer tests.
  * The only exclusion is TodoApplication (its main method is never run by tests).
* Each test has three visible parts: given (set up the situation), when (the one action being tested) and then (check
  the result). A blank line between the parts is enough; comments are optional.
* One behavior per test. A test can have several assertions, but all of them check the same behavior. If its name
  needs an "and" for two unrelated things, it is two tests.
* No logic in tests: no if, loops or calculations that mirror the production code. Expected values are written out
  literally (isEqualTo(42), not isEqualTo(a + b)), so a bug cannot be copied into the test.
* Assertions say what they mean: AssertJ's specific assertions (hasSize, contains, isEmpty...) instead of
  assertTrue(...), so a failure shows the actual value.

# CODE QUALITY STANDARDS
* Code follows the active SonarQube rules. They are checked by the analysis run before finishing every layer
  (WAY_OF_WORKING.md), not read up front. A rule is looked up in SonarQube when needed;
  sonarqube/quality-profile.xml is the exact backup of the active ones.
* Eliminate duplication ruthlessly: we favor code that can be reused. Favor generality and parameterization over
  copy/paste with different values.
* Express intent clearly through naming and structure
* Make dependencies explicit
* Keep methods small and focused on a single responsibility
* Minimize state and side effects
  * Prefer immutable objects: records for data, final fields set in the constructor.
  * Models have no setters: a change produces a new object, or goes through a method named after the business
    operation (e.g. task.complete(now) instead of setState(COMPLETED)).
  * JPA entities are the exception (they need a no-arg constructor and mutable fields). They never leave the
    repository.
* No null for absent values
  * Methods that may find nothing return Optional. Collections are returned empty, never null.
  * Parameters and fields are not null unless documented. Constructors reject null early (Objects.requireNonNull).
* Use the simplest solution that could possibly work

# COMMENTS
* Comments explain why, not what: the reason, the trade-off or the non-obvious constraint. If a comment only repeats
  the code, improve the naming instead.
* Javadoc on public types, and on public methods whose purpose is not obvious from their name.
* No commented-out code: git keeps the history.
* No TODO without a reference to where the work is tracked (e.g. // TODO TODO_APP-14: ...).

# LOGGING
* Levels
  * ERROR: an unexpected failure that needs someone's attention (e.g. our 500s).
  * WARN: something went wrong but was handled (e.g. a fallback the contract allows).
  * INFO: important events, sparingly (startup, key business actions). Not for every method call.
  * DEBUG: details for troubleshooting, off by default.
* Placeholders, not concatenation: LOG.info("Task {} created for user {}", taskId, userId).
* Exceptions go as the last argument, so the stack trace is printed: LOG.error("Could not ...", exception).
* No sensitive data in logs: no personal data (e.g. names and surnames), credentials, tokens or full request/response
  bodies. Use ids instead.
* One logger per class: private static final Logger LOG = LoggerFactory.getLogger(MyClass.class).
* Trace and request ids are in every log line automatically (see TRACING in ARCHITECTURE.md). They are never added to
  log messages by hand.
* An exception is logged once, where it is handled, never at every layer it passes through (see EXCEPTION HANDLING).

# EXCEPTION HANDLING
* Resources (connections, streams, anything AutoCloseable) are always closed with try-with-resources.
* We only catch an exception where we can actually react to it (recover, translate it, add context). Otherwise we
  let it propagate: unexpected exceptions reach the @RestControllerAdvice, which logs them once and answers 500.
* We catch the most specific exception type we can react to (e.g. DataIntegrityViolationException, not Exception).
  * Exception is only caught at the boundary (the @RestControllerAdvice).
  * Error (e.g. OutOfMemoryError, StackOverflowError) is never caught: the app cannot recover from it.
* When we catch an exception we have two options. Either we log the exception and act upon it, or we rethrow (or
  wrap and rethrow) the exception. I would say it will be unusual to do both (log + rethrow), although I wouldn't
  rule it out always.
  * We can act by returning a value that makes the app continue as normal, but only for expected outcomes that the
    method's contract defines (e.g. an external service answering 404 for a user that does not exist -> the OUT port
    returns an empty result). We never return null, an empty list or a default value to hide a real failure: if the
    call failed, the caller must know.
  * When wrapping, the original exception is always passed as the cause (new SomeException("...", e)), never just its
    message.
* Our own exceptions (domain exceptions, ValidationException) are unchecked (they extend RuntimeException). Checked
  exceptions from libraries (e.g. IOException) are caught where they appear and wrapped in an unchecked exception,
  unless they can be handled right there.
* When InterruptedException is caught, the thread's interrupt flag is restored (Thread.currentThread().interrupt())
  before rethrowing or returning. It is never swallowed.

Follow these instructions precisely, always prioritizing clean, well-tested code over quick implementation.

For the record, some of the info in this document is copied from Kent Beck.
