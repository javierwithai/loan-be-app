package com.javiermediavillavegas.loanapp

import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock

/**
 * Marks a test class that uses MockServer to stand in for an external HTTP service (TESTING.md, TEST DESIGN):
 *
 * - [MockServerExtension]: the MockServer container shared by the suite, reset before each test, and a
 *   [MockServerConnection] parameter for the test.
 * - [ResourceLock] on [MOCKSERVER] and [Execution] `SAME_THREAD`: MockServer tests run one after another, so one
 *   test's expectations never answer another test's calls. They may still overlap with the rest of the suite,
 *   including database tests.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@ExtendWith(MockServerExtension::class)
@ResourceLock(MockServerTest.MOCKSERVER)
@Execution(ExecutionMode.SAME_THREAD)
annotation class MockServerTest {

    companion object {
        /** Name of the shared resource all MockServer tests lock. */
        const val MOCKSERVER = "mockserver"
    }
}
