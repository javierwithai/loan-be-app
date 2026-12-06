package com.javiermediavillavegas.todoapp;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/**
 * Marks a test class that uses the database. Every database test uses this annotation, and nothing else, for its
 * setup (TESTING.md, TEST DESIGN):
 *
 * <ul>
 *   <li>{@link SpringBootTest} + {@link TestcontainersConfiguration}: the same setup everywhere, so all database tests
 *       share one cached Spring context, one MySQL container and one Flyway migration.</li>
 *   <li>{@link Transactional}: each test's changes are rolled back when it finishes.</li>
 *   <li>{@link ResourceLock} on {@link #DATABASE} and {@link Execution} {@code SAME_THREAD}: database tests run one
 *       after another, never overlapping, while the rest of the suite runs in parallel.</li>
 * </ul>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@ResourceLock(DatabaseTest.DATABASE)
@Execution(ExecutionMode.SAME_THREAD)
public @interface DatabaseTest {

    /** Name of the shared resource all database tests lock. */
    String DATABASE = "database";
}
