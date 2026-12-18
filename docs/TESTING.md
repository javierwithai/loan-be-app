How tests are written: what test code looks like and how tests are designed. Above all of it is the GOLDEN RULE
(CODE_QUALITY.md): never change an existing test without asking for permission first.

# TEST CODE
* Tests are written in Kotlin, with JUnit, mocks with mockito-kotlin (`mock()`, `whenever`, `verify`) and assertions
  with AssertJ.
* Use meaningful test names that describe behavior (e.g., "sumsTwoPositiveNumbers").
* Make test failures clear and informative.
* We aim at 100% real coverage: all the code tested in a meaningful way, lines and branches.
  * Enforced by the SonarQube quality gate ("Coverage on New Code" = 100%).
  * Measured with the normal tests only, so end-to-end tests cannot make up for missing layer tests.
  * The only exclusion is Application (its main method is never run by tests).
* Each test has three visible parts: given (set up the situation), when (the one action being tested) and then (check
  the result). A blank line between the parts is enough; comments are optional.
* A test shows that its steps refer to the same object: setup, action and checks name it, for example by its id.
* One behavior per test. A test can have several assertions, but all of them check the same behavior. If its name
  needs an "and" for two unrelated things, it is two tests.
* No logic in tests: no if, loops or calculations that mirror the production code. Expected values are written out
  literally (isEqualTo(42), not isEqualTo(a + b)), so a bug cannot be copied into the test.
* Assertions say what they mean: AssertJ's specific assertions (hasSize, contains, isEmpty...) instead of
  assertTrue(...), so a failure shows the actual value.

* Test data is never hidden in default values: a test says what it uses, so reading it needs no look-up.
  * Who is calling (a user, an operator) is always given, never defaulted. A user that means something has a constant
    (e.g. OPERATOR_USER_ID).
  * Data is written once as named objects (e.g. ANA, BEA, BOOK_STORE) in a file of its own, and a test says with `copy`
    only what differs from them (e.g. EVA.copy(email = "ANA@Example.com")), so the one thing the test is about is the one
    thing written in it.
  * Test helpers (builders, clients) have no default values for data or for who is calling.

# TEST DESIGN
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

* When a use case is finished, it gets its end-to-end tests: one for the use case.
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

* The log lines of ARCHITECTURE.md (LOGGING) are behaviour, and are tested like any other: what is written, what must
  not be (values sent by the caller, query strings) and that nothing is written when nothing was decided.
  * Unit tests read them with LogCapture and check the level and the whole message. The class is @Isolated: a Spring
    context starting in parallel reconfigures the logging system and drops the capture.
  * End-to-end tests read the output with OutputCaptureExtension.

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
* In tests, the base URL points at MockServer and the read timeout is short.
* MockServer runs as a TestContainers container, one shared by the whole suite.
* MockServer tests use @MockServerTest: it holds an exclusive lock and resets MockServer before each test, so they run
  one after another (they may still overlap with the other tests).
