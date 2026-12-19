package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.domain.exception.CreditDeclinedException
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.assertj.MockMvcTester
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Slice test (web layer only, no database) of how the [ApiExceptionHandler] answers the refusal of a loan by the credit
 * decision (ARCHITECTURE.md, ERRORS). A test-only controller throws it; the real handler turns it into the response.
 */
@WebMvcTest(controllers = [CreditExceptionsHandlerTest.ThrowingController::class])
@Import(CreditExceptionsHandlerTest.ThrowingController::class)
class CreditExceptionsHandlerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @Test
    fun aDeclinedLoanIsUnprocessableAndTellsEveryReasonInWordsAndInCodes() {
        assertThat(mvc.get().uri("/credit-errors/declined"))
            .hasStatus(422)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Unprocessable Content",
                  "status": 422,
                  "detail": "The loan was not approved. The purchase amount is more than your available credit of ${'$'}0.00. You have an installment that is overdue. You already have 3 active loans, the most allowed.",
                  "code": "CREDIT_DECLINED",
                  "reasons": [
                    { "code": "AMOUNT_EXCEEDS_AVAILABLE_CREDIT", "params": { "availableCredit": 0 },
                      "message": "The purchase amount is more than your available credit of ${'$'}0.00." },
                    { "code": "HAS_OVERDUE_INSTALLMENT", "message": "You have an installment that is overdue." },
                    { "code": "TOO_MANY_ACTIVE_LOANS", "params": { "maxActiveLoans": 3 },
                      "message": "You already have 3 active loans, the most allowed." }
                  ]
                }
                """.trimIndent()
            )
    }

    @Test
    fun aDeclinedLoanWithOneReasonTellsOnlyThatOne() {
        assertThat(mvc.get().uri("/credit-errors/declined-for-overdue"))
            .hasStatus(422)
            .bodyJson().extractingPath("\$.detail")
            .isEqualTo("The loan was not approved. You have an installment that is overdue.")
    }

    /** Test-only endpoint that throws the refusals of the credit decision. */
    @RestController
    @RequestMapping("/credit-errors")
    class ThrowingController {

        @GetMapping("/declined")
        fun declined() {
            throw CreditDeclinedException(
                20,
                listOf(
                    CreditDeclineReason.AmountExceedsAvailableCredit(0),
                    CreditDeclineReason.HasOverdueInstallment,
                    CreditDeclineReason.TooManyActiveLoans(3),
                ),
            )
        }

        @GetMapping("/declined-for-overdue")
        fun declinedForOverdue() {
            throw CreditDeclinedException(20, listOf(CreditDeclineReason.HasOverdueInstallment))
        }
    }
}
