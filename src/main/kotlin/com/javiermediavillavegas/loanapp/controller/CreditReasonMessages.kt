package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.dto.CreditReasonResponse
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason.AmountExceedsAvailableCredit
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason.HasOverdueInstallment
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason.TooManyActiveLoans

/**
 * The words of the reasons of a declined credit decision, written once for the two answers that give them: the
 * decision itself and the refusal of a loan. The sentence is presentation, so it lives here and not in the domain.
 */
internal object CreditReasonMessages {

    fun of(reason: CreditDeclineReason): CreditReasonResponse = when (reason) {
        is AmountExceedsAvailableCredit -> CreditReasonResponse(
            code = "AMOUNT_EXCEEDS_AVAILABLE_CREDIT",
            params = mapOf("availableCredit" to reason.availableCredit),
            message = "The purchase amount is more than your available credit of " +
                "${dollars(reason.availableCredit)}.",
        )

        HasOverdueInstallment -> CreditReasonResponse(
            code = "HAS_OVERDUE_INSTALLMENT",
            params = emptyMap(),
            message = "You have an installment that is overdue.",
        )

        is TooManyActiveLoans -> CreditReasonResponse(
            code = "TOO_MANY_ACTIVE_LOANS",
            params = mapOf("maxActiveLoans" to reason.maxActiveLoans),
            message = "You already have ${reason.maxActiveLoans} active loans, the most allowed.",
        )
    }
}
