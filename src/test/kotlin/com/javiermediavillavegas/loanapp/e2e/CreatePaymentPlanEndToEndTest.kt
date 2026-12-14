package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/**
 * End-to-end test of creating a payment plan (spec, "Creating"): real HTTP, the real application and a real MySQL.
 * Each test starts with empty tables (`@EndToEndTest`).
 */
@EndToEndTest
class CreatePaymentPlanEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { PaymentPlanApiClient(port, contextPath) }

    @Test
    fun anOperatorCreatesAPlanAndCanReadItBackFromItsLocation() {
        val created = api.create(planJson())

        assertThat(created.status).isEqualTo(201)
        assertThat(created.json.path("code").asString()).isEqualTo("PAY_IN_4")
        assertThat(created.json.path("status").asString()).isEqualTo("ACTIVE")
        assertThat(created.json.path("createdAt").asString()).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z")
        val id = created.json.path("id").asLong()
        assertThat(created.location).isEqualTo("$contextPath/v1/payment-plans/$id")

        val read = api.get(created.location!!.removePrefix(contextPath))

        assertThat(read.status).isEqualTo(200)
        assertThat(read.json).isEqualTo(created.json)
    }

    @Test
    fun invalidValuesAreAllReportedAtOnceAndNothingIsStored() {
        val invalid = planJson(code = "pay in 4", name = "  ", installments = 0, aprBasisPoints = 4000, maxAmount = 5000)

        val reply = api.create(invalid)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.problemCode()).isEqualTo("VALIDATION_FAILED")
        assertThat(reply.errorFields())
            .containsExactly("code", "name", "installments", "aprBasisPoints", "maxAmount")
        assertThat(api.list().json).isEmpty()
    }

    @Test
    fun aNegativeRateIsRejected() {
        val reply = api.create(planJson(aprBasisPoints = -100))

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("aprBasisPoints")
    }

    @Test
    fun missingFieldsAreAllReportedAsRequired() {
        val reply = api.create("{}")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields())
            .containsExactly("code", "name", "installments", "frequency", "aprBasisPoints", "minAmount", "maxAmount")
        assertThat(reply.errorCodes()).containsOnly("REQUIRED")
    }

    @Test
    fun aCallerWhoIsNotAnOperatorCannotCreateAndNothingIsStored() {
        val reply = api.create(planJson(), operatorId = "7")

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
        assertThat(api.list().json).isEmpty()
    }

    @Test
    fun withoutTheOperatorHeaderTheRequestIsRejected() {
        val reply = api.create(planJson(), operatorId = null)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Requesting-Operator-Id")
    }

    @Test
    fun aCodeThatIsAlreadyTakenIsAConflict() {
        api.create(planJson())

        val reply = api.create(planJson(name = "Another name"))

        assertThat(reply.status).isEqualTo(409)
        assertThat(reply.problemCode()).isEqualTo("PLAN_CODE_ALREADY_EXISTS")
        assertThat(api.list().planCodes()).containsExactly("PAY_IN_4")
    }

    @Test
    fun theCodeOfARetiredPlanStaysTaken() {
        val id = api.create(planJson()).json.path("id").asLong()
        api.retire(id)

        val reply = api.create(planJson())

        assertThat(reply.status).isEqualTo(409)
        assertThat(reply.problemCode()).isEqualTo("PLAN_CODE_ALREADY_EXISTS")
    }

    @Test
    fun twoRequestsCreatingTheSameCodeAtTheSameTimeGiveOneCreatedAndOneConflict() {
        val barrier = CyclicBarrier(2)
        val executor = Executors.newFixedThreadPool(2)

        val statuses = try {
            val attempts = List(2) {
                executor.submit<Int> {
                    barrier.await()
                    api.create(planJson()).status
                }
            }
            attempts.map { it.get() }
        } finally {
            executor.shutdown()
        }

        assertThat(statuses).containsExactlyInAnyOrder(201, 409)
        assertThat(api.list().planCodes()).containsExactly("PAY_IN_4")
    }
}
