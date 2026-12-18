package com.javiermediavillavegas.loanapp.domain.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of [Loan]: a copy of a quote has the totals of that quote. */
class LoanTest {

    @Test
    fun theLoanMadeFromAQuoteHasTheTotalInterestOfTheQuote() {
        assertThat(ANAS_LOAN.totalInterest).isEqualTo(ANAS_QUOTE.totalInterest)
    }

    @Test
    fun theLoanMadeFromAQuoteHasTheTotalToPayOfTheQuote() {
        assertThat(ANAS_LOAN.totalToPay).isEqualTo(ANAS_QUOTE.totalToPay)
    }
}
