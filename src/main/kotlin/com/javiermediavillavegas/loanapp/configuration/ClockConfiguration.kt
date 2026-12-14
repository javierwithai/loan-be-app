package com.javiermediavillavegas.loanapp.configuration

import java.time.Clock
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * The single source of the current date and time (ARCHITECTURE.md, DEPENDENCIES).
 *
 * Components never call `Instant.now()` or `LocalDateTime.now()`: they receive this [Clock] through their constructor
 * and call `Instant.now(clock)`. Unit tests pass `Clock.fixed(...)` instead, so time-dependent behaviour (e.g. a
 * task's creation or completion date) is deterministic.
 *
 * UTC, because the spec stores dates in UTC.
 */
@Configuration(proxyBeanMethods = false)
class ClockConfiguration {

    @Bean
    fun clock(): Clock = Clock.systemUTC()
}
