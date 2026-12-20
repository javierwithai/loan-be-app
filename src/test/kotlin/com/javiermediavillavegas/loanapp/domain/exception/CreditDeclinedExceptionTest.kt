package com.javiermediavillavegas.loanapp.domain.exception

import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test of [CreditDeclinedException]: a refusal always says why. */
class CreditDeclinedExceptionTest {

    @Test
    fun keepsTheUserAndEveryReason() {
        val reasons = listOf(CreditDeclineReason.HasOverdueInstallment, CreditDeclineReason.TooManyActiveLoans(3))

        val exception = CreditDeclinedException(20, reasons)

        assertThat(exception.userId).isEqualTo(20)
        assertThat(exception.reasons).containsExactlyElementsOf(reasons)
    }

    @Test
    fun theMessageNamesTheUserAndNoMoney() {
        val exception = CreditDeclinedException(20, listOf(CreditDeclineReason.AmountExceedsAvailableCredit(0)))

        assertThat(exception.message).isEqualTo("The loan of user 20 was not approved.")
    }

    @Test
    fun cannotBeThrownWithNoReason() {
        assertThatThrownBy { CreditDeclinedException(20, emptyList()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("A declined loan has at least one reason")
    }
}
