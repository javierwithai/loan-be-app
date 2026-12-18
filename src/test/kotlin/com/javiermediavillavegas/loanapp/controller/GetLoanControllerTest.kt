package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.LoanAdapter
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.LoanNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.services.inports.GetLoan
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.assertj.MockMvcTester

/** Slice test (web layer only) of `GET /v1/users/{userId}/loans/{loanId}`, with the use case mocked. */
@WebMvcTest(GetLoanController::class)
@Import(LoanAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class GetLoanControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var getLoan: GetLoan

    private val input = GetLoan.Input(requestingUserId = 20, userId = 20, loanId = 1)

    private fun get(path: String = "/loan-app/v1/users/20/loans/1", userId: String? = "20") =
        mvc.get().uri(path).contextPath("/loan-app")
            .let { request -> if (userId != null) request.header("Requesting-User-Id", userId) else request }

    private fun errorsOf(request: MockMvcTester.MockMvcRequestBuilder) =
        assertThat(mvc.perform(request)).hasStatus(400).bodyJson().extractingPath("\$.errors")

    @Test
    fun answersTheLoanWithItsInstallmentsAndTheDocumentedBody() {
        whenever(getLoan.get(input)).thenReturn(GetLoan.Output(ANAS_LOAN))

        val result = mvc.perform(get())

        assertThat(result).hasStatus(200).hasContentType(MediaType.APPLICATION_JSON)
        assertThat(result).bodyJson().isStrictlyEqualTo(
            """
            {
              "id": 1, "userId": 20, "merchantId": 1, "amount": 20000, "startDate": "2026-12-18",
              "plan": "MONTHS_2", "frequency": "MONTHLY", "aprBasisPoints": 1500, "status": "ACTIVE",
              "installments": [
                { "number": 1, "dueDate": "2027-01-31", "principal": 9692, "interest": 750, "total": 10442, "state": null },
                { "number": 2, "dueDate": "2027-02-28", "principal": 9813, "interest": 629, "total": 10442, "state": null }
              ],
              "totalInterest": 1379, "totalToPay": 20884, "createdAt": "2026-12-18T10:15:30Z"
            }
            """.trimIndent(),
        )
        verify(getLoan).get(input)
    }

    @Test
    fun passesTheRequestingUserTheUserAndTheLoanApart() {
        whenever(getLoan.get(GetLoan.Input(requestingUserId = 30, userId = 20, loanId = 7))).doThrow(ForbiddenException())

        assertThat(mvc.perform(get(path = "/loan-app/v1/users/20/loans/7", userId = "30"))).hasStatus(403)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson().isStrictlyEqualTo(
                """
                { "title": "Forbidden", "status": 403, "detail": "You do not have permission to do this.",
                  "code": "FORBIDDEN" }
                """.trimIndent(),
            )
    }

    @Test
    fun answers404WhenTheLoanIsNotFound() {
        whenever(getLoan.get(input)).doThrow(LoanNotFoundException(1))

        assertThat(mvc.perform(get())).hasStatus(404).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson()
            .isStrictlyEqualTo(
                """
                { "title": "Not Found", "status": 404, "detail": "We could not find that loan.",
                  "code": "LOAN_NOT_FOUND" }
                """.trimIndent(),
            )
    }

    @Test
    fun reportsAMissingUserHeader() {
        errorsOf(get(userId = null)).isEqualTo(
            listOf(
                mapOf(
                    "field" to "Requesting-User-Id",
                    "code" to "REQUIRED",
                    "message" to "We could not tell who you are. Please sign in again.",
                ),
            ),
        )
        verifyNoInteractions(getLoan)
    }

    @Test
    fun reportsAUserHeaderThatIsNotANumber() {
        errorsOf(get(userId = "abc")).isEqualTo(
            listOf(
                mapOf(
                    "field" to "Requesting-User-Id",
                    "code" to "NOT_A_NUMBER",
                    "message" to "We could not tell who you are. Please sign in again.",
                ),
            ),
        )
        verifyNoInteractions(getLoan)
    }

    @Test
    fun callsTheUserOfAPathThatIsNotANumberTheUser() {
        errorsOf(get(path = "/loan-app/v1/users/abc/loans/1")).isEqualTo(
            listOf(mapOf("field" to "userId", "code" to "NOT_A_NUMBER", "message" to "The user must be a number.")),
        )
        verifyNoInteractions(getLoan)
    }

    @Test
    fun callsTheLoanOfAPathThatIsNotANumberTheLoan() {
        errorsOf(get(path = "/loan-app/v1/users/20/loans/abc")).isEqualTo(
            listOf(mapOf("field" to "loanId", "code" to "NOT_A_NUMBER", "message" to "The loan must be a number.")),
        )
        verifyNoInteractions(getLoan)
    }
}
