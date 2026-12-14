package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.TestcontainersConfiguration
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import

/**
 * Marks an end-to-end test (TESTING.md, TEST DESIGN): the whole app runs on a real HTTP port, against the
 * TestContainers MySQL, and the test calls it over HTTP like a client would.
 *
 * - End-to-end tests live in this package and only run in `./mvnw verify`, after the normal tests (README.md). The
 *   test receives the port with `@LocalServerPort` and the context path with
 *   `@Value("${server.servlet.context-path}")`: requests go to `http://localhost:<port><context path>/...`.
 * - There is no rollback: the server handles each request on another thread, in its own transaction. Instead,
 *   [DatabaseCleanupExtension] empties the tables before each test.
 * - A test that also uses MockServer adds `@MockServerTest`, which resets MockServer before each test.
 * - [ResourceLock] on the database and [Execution] `SAME_THREAD`: end-to-end tests run one after another, so one
 *   test's cleanup never wipes another test's data.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration::class)
@ExtendWith(DatabaseCleanupExtension::class)
@ResourceLock(DatabaseTest.DATABASE)
@Execution(ExecutionMode.SAME_THREAD)
annotation class EndToEndTest
