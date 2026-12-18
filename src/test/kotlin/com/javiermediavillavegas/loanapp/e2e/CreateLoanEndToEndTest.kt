package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.LoanApiClient.Companion.loanJson
import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import com.javiermediavillavegas.loanapp.e2e.UserApiClient.Companion.OPERATOR_USER_ID
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate

/**
 * End-to-end test of taking a loan (spec, "Examples" 1 to 6): real HTTP, the real application and a real MySQL. Ana
 * (20) and Eva (30) are registered, and Book Store and the PAY_IN_4 plan (no interest, $50.00 to $1,000.00) exist. The
 * start dates are far in the future so the tests do not depend on the day they run. The detailed cases stay in the
 * layer tests.
 */
@EndToEndTest
class CreateLoanEndToEndTest {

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

    private fun takeLoan(
        key: String?,
        amount: Long = 10000,
        plan: String = "PAY_IN_4",
        startDate: String? = "2030-01-05",
        userId: Long = ANA.id,
        requestingUserId: Long? = ANA.id,
        merchantId: Long = bookStoreId,
    ) = loans.create(userId, loanJson(merchantId, amount, plan, startDate), requestingUserId, key)

    private fun count(table: String) = jdbc.queryForObject("SELECT COUNT(*) FROM $table", Int::class.java)

    @Test
    fun aUserTakesALoanAndItIsStoredWithItsInstallmentsAndNoState() {
        val reply = takeLoan("k-1")

        assertThat(reply.status).isEqualTo(201)
        val id = reply.json.path("id").asLong()
        assertThat(reply.location).isEqualTo("$contextPath/v1/users/${ANA.id}/loans/$id")
        assertThat(reply.json.path("userId").asLong()).isEqualTo(ANA.id)
        assertThat(reply.json.path("merchantId").asLong()).isEqualTo(bookStoreId)
        assertThat(reply.json.path("status").asString()).isEqualTo("ACTIVE")
        assertThat(reply.json.path("totalToPay").asLong()).isEqualTo(10000)
        val dueDates = reply.json.path("installments").asSequence().map { it.path("dueDate").asString() }.toList()
        assertThat(dueDates).containsExactly("2030-01-19", "2030-02-02", "2030-02-16", "2030-03-02")

        val stored = jdbc.queryForMap("SELECT user_id, merchant_id, amount, plan_code, status FROM loan WHERE id = ?", id)
        assertThat(stored).containsEntry("user_id", ANA.id).containsEntry("amount", 10000L)
            .containsEntry("plan_code", "PAY_IN_4").containsEntry("status", "ACTIVE")
        assertThat(count("installment")).isEqualTo(4)
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM installment WHERE state IS NULL", Int::class.java)).isEqualTo(4)
    }

    @Test
    fun aLoanWithNoStartDateStartsTheDayItWasCreated() {
        val reply = takeLoan("k-1", startDate = null)

        assertThat(reply.status).isEqualTo(201)
        val createdOn = reply.json.path("createdAt").asString().substringBefore('T')
        assertThat(reply.json.path("startDate").asString()).isEqualTo(createdOn)
    }

    @Test
    fun aRetryWithTheSameKeyIsToldTheOperationWasAlreadyPerformedAndCreatesNothingMore() {
        takeLoan("k-1")

        val retry = takeLoan("k-1")

        assertThat(retry.status).isEqualTo(409)
        assertThat(retry.problemCode()).isEqualTo("OPERATION_ALREADY_PERFORMED")
        assertThat(count("loan")).isEqualTo(1)
        assertThat(count("installment")).isEqualTo(4)
    }

    @Test
    fun ofTwoRequestsWithTheSameKeyAtTheSameTimeOneCreatesTheLoanAndTheOtherLeavesNothingBehind() {
        val barrier = CyclicBarrier(2)
        val executor = Executors.newFixedThreadPool(2)
        val replies = try {
            List(2) {
                executor.submit<PaymentPlanApiClient.Reply> {
                    barrier.await()
                    takeLoan("k-2")
                }
            }.map { it.get() }
        } finally {
            executor.shutdown()
        }

        assertThat(replies.map { it.status }).containsExactlyInAnyOrder(201, 409)
        assertThat(replies.single { it.status == 409 }.problemCode()).isEqualTo("OPERATION_ALREADY_PERFORMED")
        assertThat(count("loan")).isEqualTo(1)
        assertThat(count("installment")).isEqualTo(4)
    }

    @Test
    fun aRefusedRequestSavesNothingAndKeepsNoKeySoTheKeyCanBeUsedAgain() {
        val refused = takeLoan("k-3", amount = 4999)

        val taken = takeLoan("k-3", amount = 5000)

        assertThat(refused.status).isEqualTo(422)
        assertThat(refused.problemCode()).isEqualTo("AMOUNT_NOT_ALLOWED_FOR_PLAN")
        assertThat(taken.status).isEqualTo(201)
        assertThat(count("loan")).isEqualTo(1)
    }

    @Test
    fun aUserCannotTakeALoanForAnotherUserAndNothingIsStored() {
        val reply = takeLoan("k-4", userId = ANA.id, requestingUserId = EVA.id)

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
        assertThat(count("loan")).isEqualTo(0)
    }

    @Test
    fun aMerchantThatDoesNotExistIsNotFoundAndNothingIsStored() {
        val reply = takeLoan("k-5", merchantId = 99)

        assertThat(reply.status).isEqualTo(404)
        assertThat(reply.problemCode()).isEqualTo("MERCHANT_NOT_FOUND")
        assertThat(count("loan")).isEqualTo(0)
    }

    @Test
    fun aUserWhoIsNotRegisteredIsNotFoundAndNothingIsStored() {
        val reply = takeLoan("k-6", userId = 99, requestingUserId = 99)

        assertThat(reply.status).isEqualTo(404)
        assertThat(reply.problemCode()).isEqualTo("USER_NOT_FOUND")
        assertThat(count("loan")).isEqualTo(0)
    }

    @Test
    fun everyMissingFieldIsToldAtOnce() {
        val reply = loans.create(ANA.id, "{}", requestingUserId = ANA.id, idempotencyKey = "k-8")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("merchantId", "amount", "plan")
    }

    @Test
    fun anAmountOfZeroAndAStartDateInThePastAreToldTogether() {
        val reply = takeLoan("k-7", amount = 0, startDate = "2020-01-01")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("amount", "startDate")
        assertThat(reply.errorCodes()).containsExactly("NOT_GREATER_THAN", "NOT_IN_THE_PAST")
        assertThat(count("loan")).isEqualTo(0)
    }
}
