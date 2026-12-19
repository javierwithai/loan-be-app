package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.dto.CreditReasonResponse
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [CreditReasonMessages]: the code, the values and the sentence of each reason. */
class CreditReasonMessagesTest {

    @Test
    fun anAmountOverTheCreditSaysTheCreditAvailableInDollars() {
        assertThat(CreditReasonMessages.of(CreditDeclineReason.AmountExceedsAvailableCredit(100_000)))
            .isEqualTo(
                CreditReasonResponse(
                    code = "AMOUNT_EXCEEDS_AVAILABLE_CREDIT",
                    params = mapOf("availableCredit" to 100_000L),
                    message = "The purchase amount is more than your available credit of $1,000.00.",
                ),
            )
    }

    @Test
    fun noCreditAvailableSaysZeroDollars() {
        assertThat(CreditReasonMessages.of(CreditDeclineReason.AmountExceedsAvailableCredit(0)).message)
            .isEqualTo("The purchase amount is more than your available credit of $0.00.")
    }

    @Test
    fun anOverdueInstallmentHasNoValues() {
        assertThat(CreditReasonMessages.of(CreditDeclineReason.HasOverdueInstallment))
            .isEqualTo(
                CreditReasonResponse(
                    code = "HAS_OVERDUE_INSTALLMENT",
                    params = emptyMap(),
                    message = "You have an installment that is overdue.",
                ),
            )
    }

    @Test
    fun tooManyActiveLoansSaysHowManyAreAllowed() {
        assertThat(CreditReasonMessages.of(CreditDeclineReason.TooManyActiveLoans(3)))
            .isEqualTo(
                CreditReasonResponse(
                    code = "TOO_MANY_ACTIVE_LOANS",
                    params = mapOf("maxActiveLoans" to 3),
                    message = "You already have 3 active loans, the most allowed.",
                ),
            )
    }
}
