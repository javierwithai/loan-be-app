package com.javiermediavillavegas.todoapp.configuration;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Test-only property record: exercises the binding pattern until the app has real properties. Lives in the
 * configuration package (test sources) so {@link PropertiesConfiguration}'s scan finds it like a production record.
 */
@ConfigurationProperties("test.example")
public record ExampleProperties(String name, int limit, Duration timeout) {
}
