package com.javiermediavillavegas.todoapp;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.ResourceLock;

/**
 * Marks a test class that uses MockServer to stand in for an external HTTP service (TESTING.md, TEST DESIGN):
 *
 * <ul>
 *   <li>{@link MockServerExtension}: the MockServer container shared by the suite, reset before each test, and a
 *       {@link MockServerConnection} parameter for the test.</li>
 *   <li>{@link ResourceLock} on {@link #MOCKSERVER} and {@link Execution} {@code SAME_THREAD}: MockServer tests run
 *       one after another, so one test's expectations never answer another test's calls. They may still overlap
 *       with the rest of the suite, including database tests.</li>
 * </ul>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@ExtendWith(MockServerExtension.class)
@ResourceLock(MockServerTest.MOCKSERVER)
@Execution(ExecutionMode.SAME_THREAD)
public @interface MockServerTest {

    /** Name of the shared resource all MockServer tests lock. */
    String MOCKSERVER = "mockserver";
}
