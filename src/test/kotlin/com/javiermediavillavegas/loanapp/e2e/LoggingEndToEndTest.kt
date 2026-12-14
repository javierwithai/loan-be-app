package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.test.web.server.LocalServerPort

/** End-to-end test of the logs (ARCHITECTURE.md, LOGGING): each call to the API and each business decision. */
@EndToEndTest
@ExtendWith(OutputCaptureExtension::class)
class LoggingEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { PaymentPlanApiClient(port, contextPath) }

    private fun CapturedOutput.linesWith(text: String) = out.lines().filter { it.contains(text) }

    @Test
    fun aCreationWritesTheDecisionAndTheCallWithTheSameTraceAndRequestIds(output: CapturedOutput) {
        api.create(planJson())

        val decision = output.linesWith("created by user 1").single()
        val call = output.linesWith("POST $contextPath/v1/payment-plans answered 201").single()
        val ids = Regex("\\[[0-9a-f]{32}-[0-9a-f]{16}] \\[[0-9a-f-]{36}]")
        assertThat(ids.find(call)?.value?.substringBefore('-'))
            .isNotNull()
            .isEqualTo(ids.find(decision)?.value?.substringBefore('-'))
    }

    @Test
    fun aRefusalWritesWhyAndTheCall(output: CapturedOutput) {
        api.create(planJson(), userId = "7")

        assertThat(output.linesWith("Refused POST $contextPath/v1/payment-plans: FORBIDDEN, user 7")).hasSize(1)
        assertThat(output.linesWith("answered 403")).hasSize(1)
    }

    @Test
    fun aListWritesTheCallWithoutItsQueryString(output: CapturedOutput) {
        api.list("?amount=15000")

        assertThat(output.linesWith("GET $contextPath/v1/payment-plans answered 200")).hasSize(1)
        assertThat(output.linesWith("amount=15000").filter { it.contains("answered") }).isEmpty()
    }

    @Test
    fun aPathThatDoesNotExistIsLoggedToo(output: CapturedOutput) {
        api.get("/v1/nothing-here")

        assertThat(output.linesWith("GET $contextPath/v1/nothing-here answered 404")).hasSize(1)
    }

    @Test
    fun theApiDocumentationIsNotLogged(output: CapturedOutput) {
        api.get("/v3/api-docs")

        assertThat(output.linesWith("/v3/api-docs answered")).isEmpty()
    }
}
