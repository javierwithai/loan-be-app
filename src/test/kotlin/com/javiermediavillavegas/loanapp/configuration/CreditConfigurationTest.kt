package com.javiermediavillavegas.loanapp.configuration

import com.javiermediavillavegas.loanapp.domain.model.MaxActiveLoans
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner

/** Proves the active loans allowed come from `app.credit.max-active-loans`. A minimal context, with no database. */
class CreditConfigurationTest {

    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(PropertiesConfiguration::class.java, CreditConfiguration::class.java)

    @Test
    fun theMaximumIsTheOneOfTheProperty() {
        contextRunner
            .withPropertyValues("app.credit.max-active-loans=5")
            .run { context ->
                assertThat(context.getBean(MaxActiveLoans::class.java).count).isEqualTo(5)
            }
    }

    @Test
    fun withoutThePropertyTheMaximumIs3() {
        contextRunner.run { context ->
            assertThat(context.getBean(MaxActiveLoans::class.java).count).isEqualTo(3)
        }
    }

    @Test
    fun theApplicationDoesNotStartWithAMaximumOfZero() {
        contextRunner
            .withPropertyValues("app.credit.max-active-loans=0")
            .run { context ->
                assertThat(context).hasFailed()
                assertThat(context.startupFailure)
                    .rootCause()
                    .hasMessage("The maximum number of active loans must be greater than 0")
            }
    }
}
