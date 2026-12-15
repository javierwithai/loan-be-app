package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate

/**
 * End-to-end test of quoting a purchase (spec, "Examples"): the plans are created through the API and the schedule
 * comes from real HTTP and the real database. The start dates are far in the future so the tests do not depend on the
 * day they run. The detailed cases stay in the layer tests.
 */
@EndToEndTest
class QuoteLoanEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private val api by lazy { PaymentPlanApiClient(port, contextPath) }

    private fun createMonths3() =
        api.create(
            planJson(code = "MONTHS_3", name = "3 months", installments = 3, frequency = "MONTHLY", minAmount = 10000, maxAmount = 200000)
        )

    private fun createMonths12() =
        api.create(
            planJson(
                code = "MONTHS_12", name = "12 months", installments = 12, frequency = "MONTHLY", aprBasisPoints = 3000,
                minAmount = 50000, maxAmount = 1000000,
            )
        )

    private fun dueDates(reply: PaymentPlanApiClient.Reply): List<String> =
        reply.json.path("installments").asSequence().map { it.path("dueDate").asString() }.toList()

    private fun totals(reply: PaymentPlanApiClient.Reply): List<Long> =
        reply.json.path("installments").asSequence().map { it.path("total").asLong() }.toList()

    private fun messages(reply: PaymentPlanApiClient.Reply): List<String> =
        reply.json.path("errors").asSequence().map { it.path("message").asString() }.toList()

    @Test
    fun payInFourFromDecember15HasFourEqualInstallmentsEveryTwoWeeksStartingFourteenDaysLater() {
        api.create(planJson())

        val reply = api.get("/v1/quotes?amount=10000&plan=PAY_IN_4&startDate=2099-12-15")

        assertThat(reply.status).isEqualTo(200)
        assertThat(dueDates(reply))
            .containsExactly("2099-12-29", "2100-01-12", "2100-01-26", "2100-02-09")
        assertThat(totals(reply))
            .containsExactly(2500L, 2500L, 2500L, 2500L)
        assertThat(reply.json.path("totalInterest").asLong()).isEqualTo(0)
        assertThat(reply.json.path("totalToPay").asLong()).isEqualTo(10000)
        assertThat(reply.json.path("notices")).isEmpty()
    }

    @Test
    fun twelveMonthsAt30PercentHasTheInstallmentsAndTotalsOfTheSpecWithALastOneSmaller() {
        createMonths12()

        val reply = api.get("/v1/quotes?amount=100000&plan=MONTHS_12&startDate=2099-12-15")

        val installments = reply.json.path("installments")
        assertThat(reply.status).isEqualTo(200)
        assertThat(installments).hasSize(12)
        assertThat(installments.first().path("dueDate").asString()).isEqualTo("2099-12-31")
        assertThat(installments.first().path("principal").asLong()).isEqualTo(7249)
        assertThat(installments.first().path("interest").asLong()).isEqualTo(2500)
        assertThat(installments.last().path("dueDate").asString()).isEqualTo("2100-11-30")
        assertThat(installments.last().path("total").asLong()).isEqualTo(9745)
        assertThat(reply.json.path("totalInterest").asLong()).isEqualTo(16984)
        assertThat(reply.json.path("totalToPay").asLong()).isEqualTo(116984)
    }

    @Test
    fun aMonthlyStartWithFewerThan15DaysLeftPostponesTheFirstInstallmentAndSaysWhyWithAnyCaseOfTheCode() {
        createMonths3()

        val reply = api.get("/v1/quotes?amount=30000&plan=months_3&startDate=2099-03-20")

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json.path("plan").asString()).isEqualTo("MONTHS_3")
        assertThat(dueDates(reply))
            .containsExactly("2099-04-30", "2099-05-31", "2099-06-30")
        assertThat(reply.json.path("notices")).hasSize(1)
        val notice = reply.json.path("notices").first()
        assertThat(notice.path("code").asString()).isEqualTo("FIRST_INSTALLMENT_POSTPONED")
        assertThat(notice.path("params").path("dueDate").asString()).isEqualTo("2099-04-30")
        assertThat(notice.path("params").path("postponedFrom").asString()).isEqualTo("2099-03-31")
        assertThat(notice.path("message").asString()).isEqualTo(
            "Your first payment is due on April 30, 2099 and not on March 31, 2099, because it is a policy of the " +
                "company not to charge the first installment in the current month if there are less than 15 days " +
                "left in the month."
        )
    }

    @Test
    fun unreadableValuesAreAnsweredTogetherWithTheirSentences() {
        val reply = api.get("/v1/quotes?amount=abc")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("amount", "plan")
        assertThat(reply.errorCodes()).containsExactly("NOT_A_NUMBER", "REQUIRED")
        assertThat(messages(reply))
            .containsExactly("The purchase amount must be a number.", "Enter the payment plan.")
    }

    @Test
    fun aCodeThatNoPlanHasIsNotFound() {
        val reply = api.get("/v1/quotes?amount=10000&plan=NOPE")

        assertThat(reply.status).isEqualTo(404)
        assertThat(reply.problemCode()).isEqualTo("PLAN_NOT_FOUND")
        assertThat(reply.json.path("detail").asString()).isEqualTo("We could not find that payment plan.")
    }

    @Test
    fun aRetiredPlanIsNotOfferedAnyMore() {
        val id = api.create(planJson()).json.path("id").asLong()
        api.retire(id)

        val reply = api.get("/v1/quotes?amount=10000&plan=PAY_IN_4")

        assertThat(reply.status).isEqualTo(422)
        assertThat(reply.problemCode()).isEqualTo("PLAN_RETIRED")
        assertThat(reply.json.path("detail").asString()).isEqualTo("This plan is not offered any more.")
    }

    @Test
    fun aQuoteByACallerWhoIsNotAnOperatorWorksAndChangesNothingInTheDatabase() {
        api.create(planJson())
        val plansBefore = jdbc.queryForObject("SELECT COUNT(*) FROM payment_plan", Long::class.java)

        val reply = api.get("/v1/quotes?amount=10000&plan=PAY_IN_4&startDate=2099-12-15", userId = "7")

        assertThat(reply.status).isEqualTo(200)
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM payment_plan", Long::class.java)).isEqualTo(plansBefore)
        assertThat(api.list().planCodes()).containsExactly("PAY_IN_4")
    }
}
