package com.javiermediavillavegas.loanapp.configuration

import java.time.Clock
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of the application's clock. */
class ClockConfigurationTest {

    /**
     * The real system clock in UTC: not a fixed or offset clock left behind by mistake. The JDK's system clock is
     * equal to [Clock.systemUTC] only when it is the system clock in the UTC zone, so no timing is involved.
     */
    @Test
    fun isTheSystemClockInUtc() {
        assertThat(ClockConfiguration().clock()).isEqualTo(Clock.systemUTC())
    }
}
