package com.javiermediavillavegas.todoapp.configuration;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The single source of the current date and time (ARCHITECTURE.md, DEPENDENCIES).
 *
 * <p>Components never call {@code Instant.now()} or {@code LocalDateTime.now()}: they receive this {@link Clock}
 * through their constructor and call {@code Instant.now(clock)}. Unit tests pass {@code Clock.fixed(...)} instead,
 * so time-dependent behaviour (e.g. a task's creation or completion date) is deterministic.
 *
 * <p>UTC, because the spec stores dates in UTC.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
