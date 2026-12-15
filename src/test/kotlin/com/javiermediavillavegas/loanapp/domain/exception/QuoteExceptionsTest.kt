package com.javiermediavillavegas.loanapp.domain.exception

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the exceptions of the loan quote: the data they carry and their messages (for the logs). */
class QuoteExceptionsTest {

    @Test
    fun codeNotFoundCarriesTheCode() {
        assertThat(PaymentPlanCodeNotFoundException("PAY_IN_4").code).isEqualTo("PAY_IN_4")
    }

    @Test
    fun codeNotFoundSaysWhichCodeNoPlanHas() {
        assertThat(PaymentPlanCodeNotFoundException("PAY_IN_4")).hasMessage("No payment plan has code PAY_IN_4.")
    }

    @Test
    fun retiredCarriesTheCode() {
        assertThat(PaymentPlanRetiredException("PAY_IN_4").code).isEqualTo("PAY_IN_4")
    }

    @Test
    fun retiredSaysWhichPlanIsRetired() {
        assertThat(PaymentPlanRetiredException("PAY_IN_4")).hasMessage("Payment plan PAY_IN_4 is retired.")
    }

    @Test
    fun amountNotAllowedCarriesTheCodeAndTheLimitsOfThePlan() {
        val exception = AmountNotAllowedForPlanException("PAY_IN_4", 5000, 100000)

        assertThat(exception.code).isEqualTo("PAY_IN_4")
        assertThat(exception.minAmount).isEqualTo(5000)
        assertThat(exception.maxAmount).isEqualTo(100000)
    }

    @Test
    fun amountNotAllowedSaysWhichPlanAndWhichLimits() {
        assertThat(AmountNotAllowedForPlanException("PAY_IN_4", 5000, 100000))
            .hasMessage("The amount is outside the limits of payment plan PAY_IN_4: 5000 to 100000 cents.")
    }

    @Test
    fun amountTooSmallCarriesTheCode() {
        assertThat(AmountTooSmallForPlanException("PAY_IN_4").code).isEqualTo("PAY_IN_4")
    }

    @Test
    fun amountTooSmallSaysWhichPlanCannotSplitIt() {
        assertThat(AmountTooSmallForPlanException("PAY_IN_4"))
            .hasMessage("The amount is too small to be split with payment plan PAY_IN_4.")
    }
}
