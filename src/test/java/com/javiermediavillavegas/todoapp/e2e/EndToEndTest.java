package com.javiermediavillavegas.todoapp.e2e;

import com.javiermediavillavegas.todoapp.DatabaseTest;
import com.javiermediavillavegas.todoapp.TestcontainersConfiguration;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Marks an end-to-end test (TESTING.md, TEST DESIGN): the whole app runs on a real HTTP port, against the
 * TestContainers MySQL, and the test calls it over HTTP like a client would.
 *
 * <ul>
 *   <li>End-to-end tests live in this package and only run in {@code ./mvnw verify}, after the normal tests
 *       (README.md). The test receives the port with {@code @LocalServerPort} and the context path with
 *       {@code @Value("${server.servlet.context-path}")}: requests go to
 *       {@code http://localhost:<port><context path>/...}.</li>
 *   <li>There is no rollback: the server handles each request on another thread, in its own transaction. Instead,
 *       {@link DatabaseCleanupExtension} empties the tables before each test.</li>
 *   <li>A test that also uses MockServer adds {@code @MockServerTest}, which resets MockServer before each test.</li>
 *   <li>{@link ResourceLock} on the database and {@link Execution} {@code SAME_THREAD}: end-to-end tests run one
 *       after another, so one test's cleanup never wipes another test's data.</li>
 * </ul>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ExtendWith(DatabaseCleanupExtension.class)
@ResourceLock(DatabaseTest.DATABASE)
@Execution(ExecutionMode.SAME_THREAD)
public @interface EndToEndTest {
}
