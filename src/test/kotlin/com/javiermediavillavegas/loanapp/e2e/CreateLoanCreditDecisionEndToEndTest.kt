package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.LoanApiClient.Companion.loanJson
import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import com.javiermediavillavegas.loanapp.e2e.UserApiClient.Companion.OPERATOR_USER_ID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate

/**
 * End-to-end test of taking a loan when the credit decision declines it (spec, "Examples" 7 and 8): real HTTP, the real
 * application and a real MySQL. Ana (20) is registered with the default credit limit ($1,500.00), and Book Store and the
 * PAY_IN_4 plan (no interest, $50.00 to $1,000.00) exist. What the simulation will one day set (the state and the due
 * date of an installment) is written straight into the database. The detailed cases stay in the layer tests.
 */
@EndToEndTest
class CreateLoanCreditDecisionEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private val users by lazy { UserApiClient(port, contextPath) }
    private val plans by lazy { PaymentPlanApiClient(port, contextPath) }
    private val loans by lazy { LoanApiClient(port, contextPath) }

    private var bookStoreId = 0L

    @BeforeEach
    fun everyoneAndEverythingExists() {
        users.register(ANA)
        bookStoreId = users.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, "book-store").json.path("id").asLong()
        plans.create(planJson())
    }

    private fun takeLoan(key: String, amount: Long) =
        loans.create(ANA.id, loanJson(bookStoreId, amount, "PAY_IN_4", "2030-01-05"), ANA.id, key)

    private fun count(table: String) = jdbc.queryForObject("SELECT COUNT(*) FROM $table", Int::class.java)

    private fun reasonCodes(reply: PaymentPlanApiClient.Reply) =
        reply.json.path("reasons").asSequence().map { it.path("code").asString() }.toList()

    @Test
    fun theFourthActiveLoanIsRefusedWithItsReasonAndNothingIsSaved() {
        takeLoan("k-1", 5000)
        takeLoan("k-2", 5000)
        takeLoan("k-3", 5000)

        val reply = takeLoan("k-4", 5000)

        assertThat(reply.status).isEqualTo(422)
        assertThat(reply.problemCode()).isEqualTo("CREDIT_DECLINED")
        assertThat(reasonCodes(reply)).containsExactly("TOO_MANY_ACTIVE_LOANS")
        assertThat(reply.json.path("detail").asString())
            .isEqualTo("The loan was not approved. You already have 3 active loans, the most allowed.")
        assertThat(count("loan")).isEqualTo(3)
        assertThat(count("installment")).isEqualTo(12)
    }

    @Test
    fun aLoanOverTheCreditLeftIsRefusedWithTheCreditAvailableAndItsKeyCanBeUsedAgain() {
        takeLoan("k-1", 100000)

        val refused = takeLoan("k-2", 60000)
        val taken = takeLoan("k-2", 50000)

        assertThat(refused.status).isEqualTo(422)
        assertThat(reasonCodes(refused)).containsExactly("AMOUNT_EXCEEDS_AVAILABLE_CREDIT")
        assertThat(refused.json.path("reasons").path(0).path("params").path("availableCredit").asLong())
            .isEqualTo(50000)
        assertThat(refused.json.path("detail").asString())
            .isEqualTo("The loan was not approved. The purchase amount is more than your available credit of $500.00.")
        assertThat(taken.status).isEqualTo(201)
        assertThat(count("loan")).isEqualTo(2)
    }

    @Test
    fun eachLoanUsesUpTheCreditUntilNoneIsLeft() {
        val first = takeLoan("k-1", 100000)
        val second = takeLoan("k-2", 50000)

        val third = takeLoan("k-3", 10000)

        assertThat(first.status).isEqualTo(201)
        assertThat(second.status).isEqualTo(201)
        assertThat(third.status).isEqualTo(422)
        assertThat(third.json.path("reasons").path(0).path("params").path("availableCredit").asLong()).isEqualTo(0)
        assertThat(count("loan")).isEqualTo(2)
    }

    @Test
    fun everyReasonThatAppliesIsToldInTheOrderOfTheRules() {
        val first = takeLoan("k-1", 50000).json.path("id").asLong()
        takeLoan("k-2", 50000)
        takeLoan("k-3", 50000)
        jdbc.update("UPDATE installment SET state = 'NOT_PAID'")
        jdbc.update("UPDATE installment SET due_date = '2020-01-01' WHERE loan_id = ? AND number = 1", first)

        val reply = takeLoan("k-4", 5000)

        assertThat(reply.status).isEqualTo(422)
        assertThat(reasonCodes(reply))
            .containsExactly("AMOUNT_EXCEEDS_AVAILABLE_CREDIT", "HAS_OVERDUE_INSTALLMENT", "TOO_MANY_ACTIVE_LOANS")
        assertThat(count("loan")).isEqualTo(3)
    }

    @Test
    fun theErrorsAboutThePlanComeBeforeTheDecision() {
        takeLoan("k-1", 5000)
        takeLoan("k-2", 5000)
        takeLoan("k-3", 5000)

        val reply = takeLoan("k-4", 4999)

        assertThat(reply.status).isEqualTo(422)
        assertThat(reply.problemCode()).isEqualTo("AMOUNT_NOT_ALLOWED_FOR_PLAN")
    }
}
