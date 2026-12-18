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
 * End-to-end test of getting a loan (spec, "Examples" 4): real HTTP, the real application and a real MySQL. Ana (20) and
 * Eva (30) are registered, and Book Store and the PAY_IN_4 plan exist. The detailed cases stay in the layer tests.
 */
@EndToEndTest
class GetLoanEndToEndTest {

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

    private fun takeAnasLoan() =
        loans.create(ANA.id, loanJson(bookStoreId, 10000, "PAY_IN_4", "2030-01-05"), ANA.id, "k-1")

    private fun getLoan(userId: Long, loanId: Long, requestingUserId: Long?) =
        plans.get("/v1/users/$userId/loans/$loanId", requestingUserId?.toString())

    @Test
    fun aUserReadsTheLoanFromItsLocationAsItWasCreated() {
        val created = takeAnasLoan()

        val read = users.readByLocation(created.location!!, ANA.id)

        assertThat(read.status).isEqualTo(200)
        assertThat(read.json).isEqualTo(created.json)
    }

    @Test
    fun theInstallmentsOfTheLoanHaveTheirDatesAndNoState() {
        val id = takeAnasLoan().json.path("id").asLong()

        val read = getLoan(ANA.id, id, requestingUserId = ANA.id)

        val installments = read.json.path("installments")
        assertThat(installments.asSequence().map { it.path("dueDate").asString() }.toList())
            .containsExactly("2030-01-19", "2030-02-02", "2030-02-16", "2030-03-02")
        assertThat(installments.asSequence().map { it.path("state").isNull }.toList()).containsOnly(true)
    }

    @Test
    fun theLoanOfAnotherUserIsNotFoundExactlyAsOneThatDoesNotExist() {
        val anasLoan = takeAnasLoan().json.path("id").asLong()

        val another = getLoan(EVA.id, anasLoan, requestingUserId = EVA.id)
        val missing = getLoan(EVA.id, anasLoan + 1, requestingUserId = EVA.id)

        assertThat(another.status).isEqualTo(404)
        assertThat(another.problemCode()).isEqualTo("LOAN_NOT_FOUND")
        assertThat(another.json.path("detail").asString()).isEqualTo("We could not find that loan.")
        assertThat(missing.status).isEqualTo(404)
        assertThat(missing.json.path("detail")).isEqualTo(another.json.path("detail"))
    }

    @Test
    fun anotherUserIsNotAllowedToReadTheLoanOfAUser() {
        val id = takeAnasLoan().json.path("id").asLong()

        val reply = getLoan(ANA.id, id, requestingUserId = EVA.id)

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
    }

    @Test
    fun anOperatorIsNotAllowedToReadTheLoanOfAnotherUserEither() {
        val id = takeAnasLoan().json.path("id").asLong()

        val reply = getLoan(ANA.id, id, requestingUserId = OPERATOR_USER_ID)

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
    }

    @Test
    fun aRequestWithNoSignedInUserIsToldWhoItCouldNotTell() {
        val id = takeAnasLoan().json.path("id").asLong()

        val reply = getLoan(ANA.id, id, requestingUserId = null)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Requesting-User-Id")
    }
}
