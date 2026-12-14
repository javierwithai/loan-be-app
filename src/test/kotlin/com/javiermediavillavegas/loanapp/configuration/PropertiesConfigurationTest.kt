package com.javiermediavillavegas.loanapp.configuration

import java.time.Duration
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner

/**
 * Proves property classes in the configuration package are found and bound from properties. Uses a minimal context
 * with only [PropertiesConfiguration] (no database), so it is fast and runs in parallel.
 */
class PropertiesConfigurationTest {

    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(PropertiesConfiguration::class.java)

    @Test
    fun bindsPropertiesIntoTheDataClass() {
        contextRunner
            .withPropertyValues(
                "test.example.name=todo",
                "test.example.limit=42",
                "test.example.timeout=5s",
            )
            .run { context ->
                assertThat(context).hasSingleBean(ExampleProperties::class.java)
                assertThat(context.getBean(ExampleProperties::class.java))
                    .isEqualTo(ExampleProperties("todo", 42, Duration.ofSeconds(5)))
            }
    }
}
