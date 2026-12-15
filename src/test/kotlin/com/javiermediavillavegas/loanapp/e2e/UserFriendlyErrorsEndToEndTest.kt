package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/** End-to-end test of the errors a screen shows (ARCHITECTURE.md, ERRORS): a sentence, the rule's code and limits. */
@EndToEndTest
class UserFriendlyErrorsEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { PaymentPlanApiClient(port, contextPath) }

    @Test
    fun theRateIsExplainedInPercentagesWithItsLimitsInApiUnits() {
        val reply = api.create(planJson(aprBasisPoints = 4000))

        val error = reply.json.path("errors").single()
        assertThat(error.path("code").asString()).isEqualTo("OUT_OF_RANGE")
        assertThat(error.path("params").path("min").asInt()).isEqualTo(0)
        assertThat(error.path("params").path("max").asInt()).isEqualTo(3600)
        assertThat(error.path("message").asString()).isEqualTo("The interest rate must be between 0% and 36%.")
    }

    @Test
    fun theAmountsAreCalledPurchasesAndNotApiNames() {
        val reply = api.create(planJson(minAmount = 5000, maxAmount = 5000))

        val error = reply.json.path("errors").single()
        assertThat(error.path("field").asString()).isEqualTo("maxAmount")
        assertThat(error.path("code").asString()).isEqualTo("NOT_GREATER_THAN_FIELD")
        assertThat(error.path("message").asString())
            .isEqualTo("The maximum purchase must be greater than the minimum purchase.")
    }

    @Test
    fun aRuleWithoutLimitsHasNoParams() {
        val reply = api.create(planJson(name = "  "))

        val error = reply.json.path("errors").single()
        assertThat(error.path("code").asString()).isEqualTo("BLANK")
        assertThat(error.has("params")).isFalse()
        assertThat(error.path("message").asString()).isEqualTo("Enter the plan name.")
    }

    @Test
    fun theGeneralTextOfAnErrorCanBeShownAsItIs() {
        val forbidden = api.create(planJson(), userId = "7")
        val missing = api.get("/v1/payment-plans/99")

        assertThat(forbidden.json.path("detail").asString()).isEqualTo("You do not have permission to do this.")
        assertThat(missing.json.path("detail").asString()).isEqualTo("We could not find that payment plan.")
    }
}
