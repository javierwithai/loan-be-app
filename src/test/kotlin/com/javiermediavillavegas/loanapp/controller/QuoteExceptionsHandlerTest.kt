package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.domain.exception.AmountNotAllowedForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanRetiredException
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
 * Slice test (web layer only, no database) of how the [ApiExceptionHandler] answers the exceptions of a loan quote
 * (ARCHITECTURE.md, ERRORS). A test-only controller throws each one; the real handler turns it into the response.
 */
@WebMvcTest(controllers = [QuoteExceptionsHandlerTest.ThrowingController::class])
@Import(QuoteExceptionsHandlerTest.ThrowingController::class)
class QuoteExceptionsHandlerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @Test
    fun aCodeThatNoPlanHasIsNotFound() {
        assertThat(mvc.get().uri("/quote-errors/not-found"))
            .hasStatus(404)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Not Found",
                  "status": 404,
                  "detail": "We could not find that payment plan.",
                  "code": "PLAN_NOT_FOUND"
                }
                """.trimIndent()
            )
    }

    @Test
    fun aRetiredPlanIsUnprocessable() {
        assertThat(mvc.get().uri("/quote-errors/retired"))
            .hasStatus(422)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Unprocessable Content",
                  "status": 422,
                  "detail": "This plan is not offered any more.",
                  "code": "PLAN_RETIRED"
                }
                """.trimIndent()
            )
    }

    @Test
    fun anAmountOutsideTheLimitsOfThePlanIsUnprocessableAndSaysTheLimitsInDollarsAndInCents() {
        assertThat(mvc.get().uri("/quote-errors/not-allowed"))
            .hasStatus(422)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Unprocessable Content",
                  "status": 422,
                  "detail": "This plan accepts purchases from ${'$'}50.00 to ${'$'}1,000.00.",
                  "code": "AMOUNT_NOT_ALLOWED_FOR_PLAN",
                  "params": { "minAmount": 5000, "maxAmount": 100000 }
                }
                """.trimIndent()
            )
    }

    @Test
    fun theLimitsInTheSentenceKeepTheirCents() {
        assertThat(mvc.get().uri("/quote-errors/not-allowed-with-cents"))
            .hasStatus(422)
            .bodyJson().extractingPath("\$.detail")
            .isEqualTo("This plan accepts purchases from ${'$'}50.50 to ${'$'}12,345.67.")
    }

    @Test
    fun anAmountTooSmallToSplitIsUnprocessable() {
        assertThat(mvc.get().uri("/quote-errors/too-small"))
            .hasStatus(422)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Unprocessable Content",
                  "status": 422,
                  "detail": "The purchase is too small to split with this plan.",
                  "code": "AMOUNT_TOO_SMALL_FOR_PLAN"
                }
                """.trimIndent()
            )
    }

    /** Test-only endpoints that throw the exceptions of the quote. Nested in the test, so no other context picks it up. */
    @RestController
    @RequestMapping("/quote-errors")
    class ThrowingController {

        @GetMapping("/not-found")
        fun notFound() {
            throw PaymentPlanCodeNotFoundException("NOPE")
        }

        @GetMapping("/retired")
        fun retired() {
            throw PaymentPlanRetiredException("PAY_IN_4")
        }

        @GetMapping("/not-allowed")
        fun notAllowed() {
            throw AmountNotAllowedForPlanException("PAY_IN_4", 5000, 100000)
        }

        @GetMapping("/not-allowed-with-cents")
        fun notAllowedWithCents() {
            throw AmountNotAllowedForPlanException("PAY_IN_4", 5050, 1234567)
        }

        @GetMapping("/too-small")
        fun tooSmall() {
            throw AmountTooSmallForPlanException("PAY_IN_4")
        }
    }
}
