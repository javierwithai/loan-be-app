package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.LoanApiClient.Companion.loanJson
import com.javiermediavillavegas.loanapp.e2e.PaymentPlanApiClient.Companion.planJson
import com.javiermediavillavegas.loanapp.e2e.UserApiClient.Companion.OPERATOR_USER_ID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/**
 * End-to-end test of listing the loans of a user (spec, "Examples" 4): real HTTP, the real application and a real
 * MySQL. Ana (20) and Eva (30) are registered, and Book Store and the PAY_IN_4 plan exist. The detailed cases stay in
 * the layer tests.
 */
@EndToEndTest
class ListLoansEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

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

    private fun takeLoan(userId: Long, key: String, amount: Long = 10000): Long =
        loans.create(userId, loanJson(bookStoreId, amount, "PAY_IN_4", "2030-01-05"), userId, key)
            .json.path("id").asLong()

    private fun listLoans(userId: Long, requestingUserId: Long?) =
        plans.get("/v1/users/$userId/loans", requestingUserId?.toString())

    private fun idsOf(reply: PaymentPlanApiClient.Reply) = reply.json.asSequence().map { it.path("id").asLong() }.toList()

    @Test
    fun aUserListsTheirLoansNewestFirstEachWithItsInstallmentsAndNoState() {
        val first = takeLoan(ANA.id, "k-1", amount = 10000)
        val second = takeLoan(ANA.id, "k-2", amount = 20000)

        val reply = listLoans(ANA.id, requestingUserId = ANA.id)

        assertThat(reply.status).isEqualTo(200)
        assertThat(idsOf(reply)).containsExactly(second, first)
        assertThat(reply.json.path(0).path("totalToPay").asLong()).isEqualTo(20000)
        assertThat(reply.json.path(0).path("installments")).hasSize(4)
        val states = reply.json.path(0).path("installments").asSequence().map { it.path("state").isNull }.toList()
        assertThat(states).containsOnly(true)
    }

    @Test
    fun aUserSeesOnlyTheirOwnLoans() {
        val anas = takeLoan(ANA.id, "k-1")
        takeLoan(EVA.id, "k-2")

        val reply = listLoans(ANA.id, requestingUserId = ANA.id)

        assertThat(idsOf(reply)).containsExactly(anas)
        assertThat(reply.json.path(0).path("userId").asLong()).isEqualTo(ANA.id)
    }

    @Test
    fun aUserWithNoLoansGetsAnEmptyList() {
        takeLoan(ANA.id, "k-1")

        val reply = listLoans(EVA.id, requestingUserId = EVA.id)

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json).isEmpty()
    }

    @Test
    fun anotherUserIsNotAllowedToListTheLoansOfAUser() {
        takeLoan(ANA.id, "k-1")

        val reply = listLoans(ANA.id, requestingUserId = EVA.id)

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
    }

    @Test
    fun anOperatorIsNotAllowedToListTheLoansOfAnotherUserEither() {
        takeLoan(ANA.id, "k-1")

        val reply = listLoans(ANA.id, requestingUserId = OPERATOR_USER_ID)

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
    }

    @Test
    fun aRequestWithNoSignedInUserIsToldWhoItCouldNotTell() {
        val reply = listLoans(ANA.id, requestingUserId = null)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Requesting-User-Id")
        assertThat(reply.json.path("errors").path(0).path("message").asString())
            .isEqualTo("We could not tell who you are. Please sign in again.")
    }
}
