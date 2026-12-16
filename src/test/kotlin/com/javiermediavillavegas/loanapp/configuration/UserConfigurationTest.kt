package com.javiermediavillavegas.loanapp.configuration

import com.javiermediavillavegas.loanapp.domain.model.DefaultCreditLimit
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner

/** Proves the default credit limit comes from `app.users.default-credit-limit`. A minimal context, with no database. */
class UserConfigurationTest {

    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(PropertiesConfiguration::class.java, UserConfiguration::class.java)

    @Test
    fun theDefaultCreditLimitIsTheOneOfTheProperty() {
        contextRunner
            .withPropertyValues("app.users.default-credit-limit=200000")
            .run { context ->
                assertThat(context.getBean(DefaultCreditLimit::class.java).cents).isEqualTo(200_000)
            }
    }

    @Test
    fun withoutThePropertyTheLimitIs1500Dollars() {
        contextRunner.run { context ->
            assertThat(context.getBean(DefaultCreditLimit::class.java).cents).isEqualTo(150_000)
        }
    }

    @Test
    fun theApplicationDoesNotStartWithALimitOfZero() {
        contextRunner
            .withPropertyValues("app.users.default-credit-limit=0")
            .run { context ->
                assertThat(context).hasFailed()
                assertThat(context.startupFailure)
                    .rootCause()
                    .hasMessage("The default credit limit must be greater than 0")
            }
    }
}
