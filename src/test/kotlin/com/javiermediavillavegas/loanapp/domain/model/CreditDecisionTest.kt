package com.javiermediavillavegas.loanapp.domain.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of [CreditDecision]: its result follows from its reasons. */
class CreditDecisionTest {

    private val approved = CreditDecision(userId = 20, amount = 10000, reasons = emptyList())

    @Test
    fun withNoReasonItIsApproved() {
        assertThat(approved.result).isEqualTo(CreditDecisionResult.APPROVED)
    }

    @Test
    fun withOneReasonItIsDeclined() {
        val declined = approved.copy(reasons = listOf(CreditDeclineReason.HasOverdueInstallment))

        assertThat(declined.result).isEqualTo(CreditDecisionResult.DECLINED)
    }

    @Test
    fun withSeveralReasonsItIsDeclined() {
        val declined = approved.copy(
            reasons = listOf(CreditDeclineReason.HasOverdueInstallment, CreditDeclineReason.TooManyActiveLoans(3)),
        )

        assertThat(declined.result).isEqualTo(CreditDecisionResult.DECLINED)
    }
}
