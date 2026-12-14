package com.javiermediavillavegas.loanapp.configuration

import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.context.annotation.Configuration

/**
 * Binds the application properties into typed classes (ARCHITECTURE.md, CONFIGURATION).
 *
 * Every `@ConfigurationProperties` data class in this package is found and registered as a bean. Components receive
 * it through their constructor and never read properties themselves (no `@Value`). Only this package is scanned, so
 * property classes cannot end up anywhere else.
 *
 * Example: `@ConfigurationProperties("app.tasks") data class TaskProperties(val maxTitleLength: Int)`, bound from
 * `app.tasks.max-title-length=100`.
 */
@Configuration(proxyBeanMethods = false)
@ConfigurationPropertiesScan
class PropertiesConfiguration
