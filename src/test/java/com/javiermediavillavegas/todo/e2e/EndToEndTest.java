package com.javiermediavillavegas.todo.e2e;

import com.javiermediavillavegas.todo.TestcontainersConfiguration;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Marks an end-to-end test (ARCHITECTURE.md, TESTS): the whole app runs on a real HTTP port, against the
 * TestContainers MySQL, and the test calls it over HTTP like a client would.
 *
 * <p>End-to-end tests live in this package and only run in {@code ./mvnw verify}, after the normal tests (README.md).
 * The test receives the port with {@code @LocalServerPort}; requests go to
 * {@code http://localhost:<port>/todo-app/...} since the context path applies.
 *
 * <p>Unlike {@code @DatabaseTest}, there is no rollback: the request is handled by the server on another thread, in
 * its own transaction, so a test cannot undo what the app wrote.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
public @interface EndToEndTest {
}
