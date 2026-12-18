package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.LoanAdapter
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.services.inports.ListLoans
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

/** Slice test (web layer only) of `GET /v1/users/{userId}/loans`, with the use case mocked. */
@WebMvcTest(ListLoansController::class)
@Import(LoanAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class ListLoansControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var listLoans: ListLoans

    private val input = ListLoans.Input(requestingUserId = 20, userId = 20)
    private val newer = ANAS_LOAN.copy(id = 2)

    private fun get(path: String = "/loan-app/v1/users/20/loans", userId: String? = "20") =
        mvc.get().uri(path).contextPath("/loan-app")
            .let { request -> if (userId != null) request.header("Requesting-User-Id", userId) else request }

    @Test
    fun listsTheLoansOfTheUserInTheOrderTheUseCaseGivesThemWithTheDocumentedBody() {
        whenever(listLoans.list(input)).thenReturn(ListLoans.Output(listOf(newer, ANAS_LOAN)))

        val result = mvc.perform(get())

        assertThat(result).hasStatus(200).hasContentType(MediaType.APPLICATION_JSON)
        assertThat(result).bodyJson().extractingPath("\$[*].id").isEqualTo(listOf(2, 1))
        assertThat(result).bodyJson().extractingPath("\$[0]").isEqualTo(
            mapOf(
                "id" to 2, "userId" to 20, "merchantId" to 1, "amount" to 20000, "startDate" to "2026-12-18",
                "plan" to "MONTHS_2", "frequency" to "MONTHLY", "aprBasisPoints" to 1500, "status" to "ACTIVE",
                "installments" to listOf(
                    mapOf(
                        "number" to 1, "dueDate" to "2027-01-31", "principal" to 9692, "interest" to 750,
                        "total" to 10442, "state" to null,
                    ),
                    mapOf(
                        "number" to 2, "dueDate" to "2027-02-28", "principal" to 9813, "interest" to 629,
                        "total" to 10442, "state" to null,
                    ),
                ),
                "totalInterest" to 1379, "totalToPay" to 20884, "createdAt" to "2026-12-18T10:15:30Z",
            ),
        )
        verify(listLoans).list(input)
    }

    @Test
    fun answersAnEmptyListWhenTheUserHasNoLoans() {
        whenever(listLoans.list(input)).thenReturn(ListLoans.Output(emptyList()))

        assertThat(mvc.perform(get())).hasStatus(200).bodyJson().isStrictlyEqualTo("[]")
    }

    @Test
    fun passesTheRequestingUserAndTheUserOfThePathApart() {
        whenever(listLoans.list(ListLoans.Input(requestingUserId = 30, userId = 20))).doThrow(ForbiddenException())

        assertThat(mvc.perform(get(userId = "30"))).hasStatus(403).hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                { "title": "Forbidden", "status": 403, "detail": "You do not have permission to do this.",
                  "code": "FORBIDDEN" }
                """.trimIndent(),
            )
    }

    @Test
    fun reportsAMissingUserHeader() {
        assertThat(mvc.perform(get(userId = null))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf(
                    "field" to "Requesting-User-Id",
                    "code" to "REQUIRED",
                    "message" to "We could not tell who you are. Please sign in again.",
                ),
            ),
        )
        verifyNoInteractions(listLoans)
    }

    @Test
    fun reportsAUserHeaderThatIsNotANumber() {
        assertThat(mvc.perform(get(userId = "abc"))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf(
                    "field" to "Requesting-User-Id",
                    "code" to "NOT_A_NUMBER",
                    "message" to "We could not tell who you are. Please sign in again.",
                ),
            ),
        )
        verifyNoInteractions(listLoans)
    }

    @Test
    fun callsTheUserOfAPathThatIsNotANumberTheUser() {
        assertThat(mvc.perform(get(path = "/loan-app/v1/users/abc/loans"))).hasStatus(400).bodyJson()
            .extractingPath("\$.errors").isEqualTo(
                listOf(mapOf("field" to "userId", "code" to "NOT_A_NUMBER", "message" to "The user must be a number.")),
            )
        verifyNoInteractions(listLoans)
    }
}
