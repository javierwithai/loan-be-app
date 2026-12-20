package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.exception.CreditDeclinedException
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.springframework.mock.web.MockHttpServletRequest

/** Unit test (no Spring) of the line [ApiExceptionHandler] writes when the credit decision declines a loan. */
@Isolated
class CreditRefusalLogTest {

    private val handler = ApiExceptionHandler()
    private val log = LogCapture(ApiExceptionHandler::class.java)
    private val request = MockHttpServletRequest("POST", "/loan-app/v1/users/20/loans")
        .apply { addHeader("Requesting-User-Id", "20") }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    @Test
    fun saysEveryReasonByItsCodeAndNoMoney() {
        val reasons = listOf(CreditDeclineReason.AmountExceedsAvailableCredit(0), CreditDeclineReason.HasOverdueInstallment)

        handler.domainException(CreditDeclinedException(20, reasons), request)

        assertThat(log.lines()).containsExactly(
            "WARN Refused POST /loan-app/v1/users/20/loans: CREDIT_DECLINED, " +
                "reasons AMOUNT_EXCEEDS_AVAILABLE_CREDIT, HAS_OVERDUE_INSTALLMENT, user 20",
        )
    }
}
