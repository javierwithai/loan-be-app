package com.javiermediavillavegas.todo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Proves the whole Spring application context starts: every bean can be created and wired, and the configuration
 * is valid. If a later change breaks the wiring, this test fails before any feature test does. It runs against the
 * shared TestContainers MySQL, not the local Compose one.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class TodoApplicationTests {

    @Test
    void contextLoads() {
    }
}
