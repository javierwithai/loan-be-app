package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.exception.AmountNotAllowedForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.DomainException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanRetiredException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.springframework.mock.web.MockHttpServletRequest

/** Unit test (no Spring) of the line [ApiExceptionHandler] writes for each refusal of a loan quote. */
@Isolated
class QuoteRefusalLogTest {

    private val handler = ApiExceptionHandler()
    private val log = LogCapture(ApiExceptionHandler::class.java)
    private val request = MockHttpServletRequest("GET", "/loan-app/v1/quotes")

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    // TODO(2026-12-15, Javier) LOAN_APP-6: the handler answers these in Controller (task 8); then nothing is caught.
    private fun lineFor(exception: DomainException): List<String> {
        runCatching { handler.domainException(exception, request) }
        return log.lines()
    }

    private fun refused(reason: String) = "WARN Refused GET /loan-app/v1/quotes: $reason, user none"

    @Test
    fun saysWhichCodeNoPlanHas() {
        assertThat(lineFor(PaymentPlanCodeNotFoundException("PAY_IN_4")))
            .containsExactly(refused("PLAN_NOT_FOUND, plan PAY_IN_4"))
    }

    @Test
    fun saysWhichPlanIsRetired() {
        assertThat(lineFor(PaymentPlanRetiredException("PAY_IN_4")))
            .containsExactly(refused("PLAN_RETIRED, plan PAY_IN_4"))
    }

    @Test
    fun saysWhichPlanDoesNotAllowTheAmount() {
        assertThat(lineFor(AmountNotAllowedForPlanException("PAY_IN_4", 5000, 100000)))
            .containsExactly(refused("AMOUNT_NOT_ALLOWED_FOR_PLAN, plan PAY_IN_4"))
    }

    @Test
    fun saysWhichPlanCannotSplitTheAmount() {
        assertThat(lineFor(AmountTooSmallForPlanException("PAY_IN_4")))
            .containsExactly(refused("AMOUNT_TOO_SMALL_FOR_PLAN, plan PAY_IN_4"))
    }

    // TODO(2026-12-15, Javier) LOAN_APP-6: replaced by the real answers in Controller (task 8); remove this test then.
    @Test
    fun theAnswersAreNotWrittenYet() {
        assertThatThrownBy { handler.domainException(PaymentPlanRetiredException("PAY_IN_4"), request) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
