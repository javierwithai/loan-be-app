package com.javiermediavillavegas.todoapp.configuration;

import java.time.Clock;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit test (no Spring) of the application's clock. */
class ClockConfigurationTest {

    /**
     * The real system clock in UTC: not a fixed or offset clock left behind by mistake. The JDK's system clock is
     * equal to {@link Clock#systemUTC()} only when it is the system clock in the UTC zone, so no timing is involved.
     */
    @Test
    void isTheSystemClockInUtc() {
        assertThat(new ClockConfiguration().clock()).isEqualTo(Clock.systemUTC());
    }
}
