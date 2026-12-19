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
 * End-to-end test of asking for a credit decision (spec, "Examples" 1 to 6 and 8): real HTTP, the real application and a
 * real MySQL. Ana (20) and Eva (30) are registered with the default credit limit ($1,500.00), and Book Store and the
 * PAY_IN_4 plan (no interest, $50.00 to $1,000.00) exist. Loans are taken through the API; what the simulation will one
 * day set (the state and the due date of an installment) is written straight into the database. The detailed cases stay
 * in the layer tests.
 */
@EndToEndTest
class GetCreditDecisionEndToEndTest {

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
        users.register(EVA)
        bookStoreId = users.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, "book-store").json.path("id").asLong()
        plans.create(planJson())
    }

    private fun takeLoan(userId: Long, key: String, amount: Long): Long =
        loans.create(userId, loanJson(bookStoreId, amount, "PAY_IN_4", "2030-01-05"), userId, key)
            .json.path("id").asLong()

    private fun decisionFor(userId: Long, requestingUserId: Long?, amount: String?) =
        plans.get(
            "/v1/users/$userId/credit-decisions" + if (amount != null) "?amount=$amount" else "",
            requestingUserId?.toString(),
        )

    private fun count(table: String) = jdbc.queryForObject("SELECT COUNT(*) FROM $table", Int::class.java)

    private fun reasonCodes(reply: PaymentPlanApiClient.Reply) =
        reply.json.path("reasons").asSequence().map { it.path("code").asString() }.toList()

    private fun setState(loanId: Long, number: Int, state: String) {
        jdbc.update("UPDATE installment SET state = ? WHERE loan_id = ? AND number = ?", state, loanId, number)
    }

    private fun setDueDate(loanId: Long, number: Int, dueDate: String) {
        jdbc.update("UPDATE installment SET due_date = ? WHERE loan_id = ? AND number = ?", dueDate, loanId, number)
    }

    @Test
    fun aUserWithNoLoansIsApprovedUpToTheirCreditLimitAndNothingIsStored() {
        val reply = decisionFor(ANA.id, ANA.id, "150000")

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json.path("userId").asLong()).isEqualTo(ANA.id)
        assertThat(reply.json.path("amount").asLong()).isEqualTo(150000)
        assertThat(reply.json.path("result").asString()).isEqualTo("APPROVED")
        assertThat(reply.json.path("reasons")).isEmpty()
        assertThat(count("loan")).isEqualTo(0)
        assertThat(count("installment")).isEqualTo(0)
    }

    @Test
    fun anAmountOverTheCreditLimitIsDeclinedAsAnAnswerWithTheCreditAvailable() {
        val reply = decisionFor(ANA.id, ANA.id, "150001")

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json.path("result").asString()).isEqualTo("DECLINED")
        assertThat(reasonCodes(reply)).containsExactly("AMOUNT_EXCEEDS_AVAILABLE_CREDIT")
        assertThat(reply.json.path("reasons").path(0).path("params").path("availableCredit").asLong()).isEqualTo(150000)
        assertThat(reply.json.path("reasons").path(0).path("message").asString())
            .isEqualTo("The purchase amount is more than your available credit of $1,500.00.")
    }

    @Test
    fun aLoanWithNoInstallmentStateUsesCreditAndPayingInstallmentsFreesIt() {
        val loanId = takeLoan(ANA.id, "k-1", amount = 100000)

        val beforePaying = decisionFor(ANA.id, ANA.id, "50001")
        setState(loanId, 1, "PAID")
        setState(loanId, 2, "PAID")
        val afterPaying = decisionFor(ANA.id, ANA.id, "100000")

        assertThat(beforePaying.json.path("result").asString()).isEqualTo("DECLINED")
        assertThat(beforePaying.json.path("reasons").path(0).path("params").path("availableCredit").asLong())
            .isEqualTo(50000)
        assertThat(afterPaying.json.path("result").asString()).isEqualTo("APPROVED")
        assertThat(decisionFor(ANA.id, ANA.id, "100001").json.path("result").asString()).isEqualTo("DECLINED")
    }

    @Test
    fun theLoansOfAnotherUserDoNotUseUpTheCredit() {
        takeLoan(EVA.id, "k-1", amount = 100000)

        assertThat(decisionFor(ANA.id, ANA.id, "150000").json.path("result").asString()).isEqualTo("APPROVED")
    }

    @Test
    fun anInstallmentNotPaidAndDueBeforeTodayDeclinesAsOverdue() {
        val loanId = takeLoan(ANA.id, "k-1", amount = 10000)
        setState(loanId, 1, "NOT_PAID")
        setDueDate(loanId, 1, "2020-01-01")

        val reply = decisionFor(ANA.id, ANA.id, "5000")

        assertThat(reply.json.path("result").asString()).isEqualTo("DECLINED")
        assertThat(reasonCodes(reply)).containsExactly("HAS_OVERDUE_INSTALLMENT")
        assertThat(reply.json.path("reasons").path(0).has("params")).isFalse()
    }

    @Test
    fun anInstallmentWithNoStateIsNotOverdueEvenIfItsDueDateHasPassed() {
        val loanId = takeLoan(ANA.id, "k-1", amount = 10000)
        setDueDate(loanId, 1, "2020-01-01")

        assertThat(decisionFor(ANA.id, ANA.id, "5000").json.path("result").asString()).isEqualTo("APPROVED")
    }

    @Test
    fun theFourthActiveLoanIsDeclinedAndTheThirdIsNot() {
        takeLoan(ANA.id, "k-1", amount = 5000)
        takeLoan(ANA.id, "k-2", amount = 5000)
        val withTwo = decisionFor(ANA.id, ANA.id, "5000")
        takeLoan(ANA.id, "k-3", amount = 5000)

        val withThree = decisionFor(ANA.id, ANA.id, "5000")

        assertThat(withTwo.json.path("result").asString()).isEqualTo("APPROVED")
        assertThat(reasonCodes(withThree)).containsExactly("TOO_MANY_ACTIVE_LOANS")
        assertThat(withThree.json.path("reasons").path(0).path("params").path("maxActiveLoans").asInt()).isEqualTo(3)
        assertThat(withThree.json.path("reasons").path(0).path("message").asString())
            .isEqualTo("You already have 3 active loans, the most allowed.")
    }

    @Test
    fun everyReasonThatAppliesIsToldInTheOrderOfTheRules() {
        val first = takeLoan(ANA.id, "k-1", amount = 50000)
        takeLoan(ANA.id, "k-2", amount = 50000)
        takeLoan(ANA.id, "k-3", amount = 50000)
        jdbc.update("UPDATE installment SET state = 'NOT_PAID'")
        setDueDate(first, 1, "2020-01-01")

        val reply = decisionFor(ANA.id, ANA.id, "5000")

        assertThat(reply.json.path("result").asString()).isEqualTo("DECLINED")
        assertThat(reasonCodes(reply))
            .containsExactly("AMOUNT_EXCEEDS_AVAILABLE_CREDIT", "HAS_OVERDUE_INSTALLMENT", "TOO_MANY_ACTIVE_LOANS")
        assertThat(reply.json.path("reasons").path(0).path("params").path("availableCredit").asLong()).isEqualTo(0)
    }

    @Test
    fun askingForADecisionOfAnotherUserIsForbidden() {
        val reply = decisionFor(ANA.id, EVA.id, "5000")

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
    }

    @Test
    fun aUserWhoIsNotRegisteredIsNotFound() {
        val reply = decisionFor(99, 99, "5000")

        assertThat(reply.status).isEqualTo(404)
        assertThat(reply.problemCode()).isEqualTo("USER_NOT_FOUND")
    }

    @Test
    fun aRequestWithNoUserHeaderCannotBeRead() {
        val reply = decisionFor(ANA.id, null, "5000")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Requesting-User-Id")
    }

    @Test
    fun aMissingAmountIsTold() {
        val reply = decisionFor(ANA.id, ANA.id, null)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("amount")
        assertThat(reply.errorCodes()).containsExactly("REQUIRED")
        assertThat(reply.json.path("errors").path(0).path("message").asString()).isEqualTo("Enter the purchase amount.")
    }

    @Test
    fun anAmountThatIsNotANumberIsTold() {
        val reply = decisionFor(ANA.id, ANA.id, "ten")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorCodes()).containsExactly("NOT_A_NUMBER")
        assertThat(reply.json.path("errors").path(0).path("message").asString())
            .isEqualTo("The purchase amount must be a number.")
    }

    @Test
    fun anAmountThatIsNotGreaterThanZeroIsTold() {
        val reply = decisionFor(ANA.id, ANA.id, "0")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorCodes()).containsExactly("NOT_GREATER_THAN")
        assertThat(reply.json.path("errors").path(0).path("message").asString())
            .isEqualTo("The purchase amount must be greater than $0.00.")
    }
}
