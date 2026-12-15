package com.javiermediavillavegas.loanapp.domain.model

import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of [QuoteInstallment]. */
class QuoteInstallmentTest {

    private fun installment(principal: Long, interest: Long) =
        QuoteInstallment(1, LocalDate.of(2026, 3, 31), principal, interest)

    @Test
    fun theTotalIsThePrincipalPlusTheInterest() {
        assertThat(installment(principal = 9692, interest = 750).total).isEqualTo(10442)
    }

    @Test
    fun theTotalIsThePrincipalWhenThereIsNoInterest() {
        assertThat(installment(principal = 2500, interest = 0).total).isEqualTo(2500)
    }
}
