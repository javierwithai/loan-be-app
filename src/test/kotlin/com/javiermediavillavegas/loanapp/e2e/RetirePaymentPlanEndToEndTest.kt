package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/** End-to-end test of retiring a payment plan (spec, "Retiring"): only an operator can, and only once. */
@EndToEndTest
class RetirePaymentPlanEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { PaymentPlanApiClient(port, contextPath) }

    private fun createdId() = api.create(planJson()).json.path("id").asLong()

    @Test
    fun anOperatorRetiresAPlanAndItLeavesTheActiveList() {
        val id = createdId()

        val reply = api.retire(id)

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json.path("status").asString()).isEqualTo("RETIRED")
        assertThat(reply.json.path("code").asString()).isEqualTo("PAY_IN_4")
        assertThat(api.list().json).isEmpty()
        assertThat(api.get("/v1/payment-plans/$id").json.path("status").asString()).isEqualTo("RETIRED")
    }

    @Test
    fun retiringAPlanTwiceIsAConflict() {
        val id = createdId()
        api.retire(id)

        val reply = api.retire(id)

        assertThat(reply.status).isEqualTo(409)
        assertThat(reply.problemCode()).isEqualTo("PLAN_ALREADY_RETIRED")
        assertThat(reply.json.path("detail").asString()).isEqualTo("Payment plan $id is already retired.")
    }

    @Test
    fun aPlanThatDoesNotExistIsNotFound() {
        val reply = api.retire(99)

        assertThat(reply.status).isEqualTo(404)
        assertThat(reply.problemCode()).isEqualTo("PLAN_NOT_FOUND")
    }

    @Test
    fun aCallerWhoIsNotAnOperatorCannotRetireAndThePlanStaysActive() {
        val id = createdId()

        val reply = api.retire(id, operatorId = "7")

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
        assertThat(api.get("/v1/payment-plans/$id").json.path("status").asString()).isEqualTo("ACTIVE")
    }

    @Test
    fun onlyRetiredIsAcceptedAsTheNewStatus() {
        val id = createdId()

        val reply = api.retire(id, body = """{ "status": "ACTIVE" }""")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("status")
        assertThat(api.get("/v1/payment-plans/$id").json.path("status").asString()).isEqualTo("ACTIVE")
    }

    @Test
    fun aMissingStatusIsRejected() {
        val id = createdId()

        val reply = api.retire(id, body = "{}")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorCodes()).containsExactly("REQUIRED")
    }

    @Test
    fun withoutTheOperatorHeaderTheRequestIsRejected() {
        val id = createdId()

        val reply = api.retire(id, operatorId = null)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Requesting-Operator-Id")
    }

    @Test
    fun twoRequestsRetiringTheSamePlanAtTheSameTimeGiveOneSuccessAndOneConflict() {
        val id = createdId()
        val barrier = CyclicBarrier(2)
        val executor = Executors.newFixedThreadPool(2)

        val statuses = try {
            val attempts = List(2) {
                executor.submit<Int> {
                    barrier.await()
                    api.retire(id).status
                }
            }
            attempts.map { it.get() }
        } finally {
            executor.shutdown()
        }

        assertThat(statuses).containsExactlyInAnyOrder(200, 409)
    }
}
