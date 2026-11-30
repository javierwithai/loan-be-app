package com.javiermediavillavegas.todoapp.configuration;

import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Configuration;

/**
 * Binds the application properties into typed records (ARCHITECTURE.md, CONFIGURATION).
 *
 * <p>Every {@code @ConfigurationProperties} record in this package is found and registered as a bean. Components
 * receive the record through their constructor and never read properties themselves (no {@code @Value}). Only this
 * package is scanned, so property records cannot end up anywhere else.
 *
 * <p>Example:
 * <pre>{@code
 * @ConfigurationProperties("app.tasks")
 * public record TaskProperties(int maxTitleLength) {}
 * }</pre>
 * bound from {@code app.tasks.max-title-length=100}.
 */
@Configuration(proxyBeanMethods = false)
@ConfigurationPropertiesScan
public class PropertiesConfiguration {
}
