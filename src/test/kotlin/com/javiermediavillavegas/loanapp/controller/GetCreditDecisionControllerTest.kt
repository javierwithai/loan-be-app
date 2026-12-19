package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.CreditDecisionAdapter
import com.javiermediavillavegas.loanapp.controller.validator.CreditDecisionQueryValidator
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import com.javiermediavillavegas.loanapp.domain.model.CreditDecision
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionValues
import com.javiermediavillavegas.loanapp.domain.services.inports.DecideCredit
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

/** Slice test (web layer only) of `GET /v1/users/{userId}/credit-decisions`, with the use case mocked. */
@WebMvcTest(GetCreditDecisionController::class)
@Import(CreditDecisionQueryValidator::class, CreditDecisionAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class GetCreditDecisionControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var decideCredit: DecideCredit

    private val input = DecideCredit.Input(requestingUserId = 20, userId = 20, values = CreditDecisionValues(10000))

    private fun get(
        path: String = "/loan-app/v1/users/20/credit-decisions",
        amount: String? = "10000",
        requestingUser: String? = "20",
    ) = mvc.get().uri(path).contextPath("/loan-app")
        .let { request -> if (amount != null) request.param("amount", amount) else request }
        .let { request -> if (requestingUser != null) request.header("Requesting-User-Id", requestingUser) else request }

    @Test
    fun answersAnApprovedDecisionWithTheDocumentedBody() {
        whenever(decideCredit.decide(input))
            .thenReturn(DecideCredit.Output(CreditDecision(userId = 20, amount = 10000, reasons = emptyList())))

        val result = mvc.perform(get())

        assertThat(result).hasStatus(200).hasContentType(MediaType.APPLICATION_JSON).bodyJson().isStrictlyEqualTo(
            """{ "userId": 20, "amount": 10000, "result": "APPROVED", "reasons": [] }""",
        )
        verify(decideCredit).decide(input)
    }

    @Test
    fun answersADeclinedDecisionAsAnAnswerWithEveryReasonAndNoEmptyParams() {
        val reasons = listOf(
            CreditDeclineReason.AmountExceedsAvailableCredit(0),
            CreditDeclineReason.HasOverdueInstallment,
            CreditDeclineReason.TooManyActiveLoans(3),
        )
        whenever(decideCredit.decide(input))
            .thenReturn(DecideCredit.Output(CreditDecision(userId = 20, amount = 10000, reasons = reasons)))

        assertThat(mvc.perform(get())).hasStatus(200).bodyJson().isStrictlyEqualTo(
            """
            { "userId": 20, "amount": 10000, "result": "DECLINED", "reasons": [
              { "code": "AMOUNT_EXCEEDS_AVAILABLE_CREDIT", "params": { "availableCredit": 0 },
                "message": "The purchase amount is more than your available credit of ${'$'}0.00." },
              { "code": "HAS_OVERDUE_INSTALLMENT", "message": "You have an installment that is overdue." },
              { "code": "TOO_MANY_ACTIVE_LOANS", "params": { "maxActiveLoans": 3 },
                "message": "You already have 3 active loans, the most allowed." }
            ] }
            """.trimIndent(),
        )
    }

    @Test
    fun passesTheRequestingUserAndTheUserOfThePathApart() {
        val other = DecideCredit.Input(requestingUserId = 30, userId = 20, values = CreditDecisionValues(10000))
        whenever(decideCredit.decide(other)).doThrow(ForbiddenException())

        assertThat(mvc.perform(get(requestingUser = "30"))).hasStatus(403)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson().isStrictlyEqualTo(
                """
                { "title": "Forbidden", "status": 403, "detail": "You do not have permission to do this.",
                  "code": "FORBIDDEN" }
                """.trimIndent(),
            )
    }

    @Test
    fun answersNotFoundForAUserWhoIsNotRegistered() {
        whenever(decideCredit.decide(input)).doThrow(UserNotFoundException(20))

        assertThat(mvc.perform(get())).hasStatus(404).hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                { "title": "Not Found", "status": 404, "detail": "We could not find that user.",
                  "code": "USER_NOT_FOUND" }
                """.trimIndent(),
            )
    }

    @Test
    fun reportsAnAmountThatIsNotGreaterThanZeroWithTheWordsOfAPurchase() {
        val zero = input.copy(values = CreditDecisionValues(0))
        val failure = ValidationFailedException(
            Subject.CREDIT_DECISION,
            listOf(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))),
        )
        whenever(decideCredit.decide(zero)).doThrow(failure)

        assertThat(mvc.perform(get(amount = "0"))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf(
                    "field" to "amount",
                    "code" to "NOT_GREATER_THAN",
                    "params" to mapOf("limit" to 0),
                    "message" to "The purchase amount must be greater than $0.00.",
                ),
            ),
        )
    }

    @Test
    fun reportsAMissingAmountAndAsksNothing() {
        assertThat(mvc.perform(get(amount = null))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "amount", "code" to "REQUIRED", "message" to "Enter the purchase amount.")),
        )
        verifyNoInteractions(decideCredit)
    }

    @Test
    fun reportsAnAmountThatIsNotANumberAndAsksNothing() {
        assertThat(mvc.perform(get(amount = "ten"))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf("field" to "amount", "code" to "NOT_A_NUMBER", "message" to "The purchase amount must be a number."),
            ),
        )
        verifyNoInteractions(decideCredit)
    }

    @Test
    fun reportsAMissingUserHeader() {
        assertThat(mvc.perform(get(requestingUser = null))).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(
                listOf(
                    mapOf(
                        "field" to "Requesting-User-Id",
                        "code" to "REQUIRED",
                        "message" to "We could not tell who you are. Please sign in again.",
                    ),
                ),
            )
        verifyNoInteractions(decideCredit)
    }

    @Test
    fun reportsAUserHeaderThatIsNotANumber() {
        assertThat(mvc.perform(get(requestingUser = "abc"))).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(
                listOf(
                    mapOf(
                        "field" to "Requesting-User-Id",
                        "code" to "NOT_A_NUMBER",
                        "message" to "We could not tell who you are. Please sign in again.",
                    ),
                ),
            )
        verifyNoInteractions(decideCredit)
    }

    @Test
    fun callsTheUserOfAPathThatIsNotANumberTheUser() {
        assertThat(mvc.perform(get(path = "/loan-app/v1/users/abc/credit-decisions"))).hasStatus(400).bodyJson()
            .extractingPath("\$.errors").isEqualTo(
                listOf(mapOf("field" to "userId", "code" to "NOT_A_NUMBER", "message" to "The user must be a number.")),
            )
        verifyNoInteractions(decideCredit)
    }
}
