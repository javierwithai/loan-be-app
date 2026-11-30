package com.javiermediavillavegas.todoapp.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves property records in the configuration package are found and bound from properties. Uses a minimal context
 * with only {@link PropertiesConfiguration} (no database), so it is fast and runs in parallel.
 */
class PropertiesConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void bindsPropertiesIntoTheRecord() {
        contextRunner
                .withPropertyValues(
                        "test.example.name=todo",
                        "test.example.limit=42",
                        "test.example.timeout=5s")
                .run(context -> {
                    assertThat(context).hasSingleBean(ExampleProperties.class);
                    assertThat(context.getBean(ExampleProperties.class))
                            .isEqualTo(new ExampleProperties("todo", 42, Duration.ofSeconds(5)));
                });
    }
}
