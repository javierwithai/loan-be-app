package com.javiermediavillavegas.loanapp

import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.transaction.annotation.Transactional

/**
 * Marks a test class that uses the database. Every database test uses this annotation, and nothing else, for its
 * setup (TESTING.md, TEST DESIGN):
 *
 * - [SpringBootTest] + [TestcontainersConfiguration]: the same setup everywhere, so all database tests share one
 *   cached Spring context, one MySQL container and one Flyway migration.
 * - [Transactional]: each test's changes are rolled back when it finishes.
 * - [ResourceLock] on [DATABASE] and [Execution] `SAME_THREAD`: database tests run one after another, never
 *   overlapping, while the rest of the suite runs in parallel.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@SpringBootTest
@Import(TestcontainersConfiguration::class)
@Transactional
@ResourceLock(DatabaseTest.DATABASE)
@Execution(ExecutionMode.SAME_THREAD)
annotation class DatabaseTest {

    companion object {
        /** Name of the shared resource all database tests lock. */
        const val DATABASE = "database"
    }
}
