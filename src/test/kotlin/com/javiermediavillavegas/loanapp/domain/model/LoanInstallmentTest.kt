package com.javiermediavillavegas.loanapp.domain.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of [LoanInstallment]: a copy of a quoted installment has the same total. */
class LoanInstallmentTest {

    @Test
    fun theCopyOfAQuotedInstallmentHasTheTotalOfTheQuotedOne() {
        val quoted = ANAS_QUOTE.installments.first()

        val installment = installmentOf(quoted)

        assertThat(installment.total).isEqualTo(quoted.total)
    }
}
