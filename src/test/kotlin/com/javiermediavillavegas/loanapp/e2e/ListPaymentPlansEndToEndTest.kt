package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/**
 * End-to-end test of listing payment plans (spec, "Reading"): the active ones are public, the retired ones are for
 * operators, and the amount filters. The four example plans of the spec are created before each test.
 */
@EndToEndTest
class ListPaymentPlansEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { PaymentPlanApiClient(port, contextPath) }

    @BeforeEach
    fun createTheExamplePlans() {
        api.create(planJson("PAY_IN_4", "Pay in 4", 4, "BIWEEKLY", 0, 5000, 100000))
        api.create(planJson("MONTHS_3", "3 months", 3, "MONTHLY", 0, 10000, 200000))
        api.create(planJson("MONTHS_6", "6 months", 6, "MONTHLY", 1500, 20000, 500000))
        api.create(planJson("MONTHS_12", "12 months", 12, "MONTHLY", 3000, 50000, 1000000))
    }

    @Test
    fun anyoneListsTheActivePlansOrderedByCode() {
        val reply = api.list()

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.planCodes()).containsExactly("MONTHS_12", "MONTHS_3", "MONTHS_6", "PAY_IN_4")
    }

    @Test
    fun aCallerWhoIsNotAnOperatorListsTheActivePlansToo() {
        val reply = api.list(operatorId = "7")

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.planCodes()).hasSize(4)
    }

    @Test
    fun theAmountKeepsOnlyThePlansThatAcceptIt() {
        assertThat(api.list("?amount=15000").planCodes()).containsExactly("MONTHS_3", "PAY_IN_4")
    }

    @Test
    fun theLimitsOfThePlansAreIncluded() {
        assertThat(api.list("?amount=5000").planCodes()).containsExactly("PAY_IN_4")
        assertThat(api.list("?amount=100000").planCodes())
            .containsExactly("MONTHS_12", "MONTHS_3", "MONTHS_6", "PAY_IN_4")
        assertThat(api.list("?amount=100001").planCodes()).containsExactly("MONTHS_12", "MONTHS_3", "MONTHS_6")
    }

    @Test
    fun anAmountNoPlanAcceptsGivesAnEmptyList() {
        val reply = api.list("?amount=4999")

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json).isEmpty()
    }

    @Test
    fun aRetiredPlanIsNotListedExceptToAnOperatorAskingForAll() {
        val retiredId = api.list().json.first { it.path("code").asString() == "MONTHS_3" }.path("id").asLong()
        api.retire(retiredId)

        assertThat(api.list().planCodes()).containsExactly("MONTHS_12", "MONTHS_6", "PAY_IN_4")
        val all = api.list("?status=ALL", operatorId = "1")
        assertThat(all.planCodes()).containsExactly("MONTHS_12", "MONTHS_3", "MONTHS_6", "PAY_IN_4")
        assertThat(all.json.first { it.path("code").asString() == "MONTHS_3" }.path("status").asString())
            .isEqualTo("RETIRED")
    }

    @Test
    fun statusAllAndTheAmountCanBeUsedTogether() {
        val reply = api.list("?status=ALL&amount=15000", operatorId = "1")

        assertThat(reply.planCodes()).containsExactly("MONTHS_3", "PAY_IN_4")
    }

    @Test
    fun aCallerWhoIsNotAnOperatorCannotAskForAll() {
        val reply = api.list("?status=ALL", operatorId = "7")

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
    }

    @Test
    fun statusAllWithoutTheOperatorHeaderIsRejected() {
        val reply = api.list("?status=ALL")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Requesting-Operator-Id")
    }

    @Test
    fun anUnknownStatusIsRejected() {
        val reply = api.list("?status=DONE")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("status")
    }

    @Test
    fun anAmountOfZeroIsRejectedByTheDomain() {
        val reply = api.list("?amount=0")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.problemCode()).isEqualTo("VALIDATION_FAILED")
        assertThat(reply.errorFields()).containsExactly("amount")
    }

    @Test
    fun anAmountThatIsNotANumberIsRejected() {
        val reply = api.list("?amount=abc")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("amount")
    }
}
