package com.javiermediavillavegas.loanapp.configuration

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Test-only property class: exercises the binding pattern until the app has real properties. Lives in the
 * configuration package (test sources) so [PropertiesConfiguration]'s scan finds it like a production one.
 */
@ConfigurationProperties("test.example")
data class ExampleProperties(
    val name: String = "",
    val limit: Int = 0,
    val timeout: Duration = Duration.ZERO,
)
