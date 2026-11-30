package com.javiermediavillavegas.todo;

import org.junit.jupiter.api.Test;

/**
 * Proves the whole Spring application context starts: every bean can be created and wired, and the configuration
 * is valid. If a later change breaks the wiring, this test fails before any feature test does. It runs against the
 * shared TestContainers MySQL, not the local Compose one.
 */
@DatabaseTest
class TodoApplicationTests {

    @Test
    void contextLoads() {
        // Empty on purpose: the test passes when the application context starts, and fails when it cannot.
    }
}
