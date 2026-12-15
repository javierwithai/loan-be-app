package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/** End-to-end test of reading one payment plan (spec, "Reading"): plans are public data. */
@EndToEndTest
class GetPaymentPlanEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { PaymentPlanApiClient(port, contextPath) }

    private fun createdId() = api.create(planJson()).json.path("id").asLong()

    @Test
    fun anyoneCanReadAPlanWithoutAnyIdentityHeader() {
        val id = createdId()

        val reply = api.get("/v1/payment-plans/$id")

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json.path("code").asString()).isEqualTo("PAY_IN_4")
        assertThat(reply.json.path("frequency").asString()).isEqualTo("BIWEEKLY")
        assertThat(reply.json.path("minAmount").asLong()).isEqualTo(5000)
    }

    @Test
    fun aCallerWhoIsNotAnOperatorCanReadAPlanToo() {
        val id = createdId()

        val reply = api.get("/v1/payment-plans/$id", userId = "7")

        assertThat(reply.status).isEqualTo(200)
    }

    @Test
    fun aRetiredPlanCanStillBeRead() {
        val id = createdId()
        api.retire(id)

        val reply = api.get("/v1/payment-plans/$id")

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json.path("status").asString()).isEqualTo("RETIRED")
    }

    @Test
    fun aPlanThatDoesNotExistIsNotFound() {
        val reply = api.get("/v1/payment-plans/99")

        assertThat(reply.status).isEqualTo(404)
        assertThat(reply.problemCode()).isEqualTo("PLAN_NOT_FOUND")
        assertThat(reply.json.path("detail").asString()).isEqualTo("We could not find that payment plan.")
    }

    @Test
    fun anIdThatIsNotANumberIsRejected() {
        val reply = api.get("/v1/payment-plans/abc")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("planId")
    }
}
