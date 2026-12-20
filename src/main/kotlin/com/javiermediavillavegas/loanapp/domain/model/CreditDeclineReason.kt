package com.javiermediavillavegas.loanapp.domain.model

/** Why a credit decision declined a loan. A decision lists every reason that applies, not only the first. */
sealed interface CreditDeclineReason {

    /**
     * The amount is more than the credit left.
     *
     * @param availableCredit in cents: the credit limit minus what is still to be paid, and never below 0
     */
    data class AmountExceedsAvailableCredit(val availableCredit: Long) : CreditDeclineReason

    /** An installment of the user was due before today and is not paid. */
    data object HasOverdueInstallment : CreditDeclineReason

    /**
     * The user has as many active loans as are allowed.
     *
     * @param maxActiveLoans how many are allowed
     */
    data class TooManyActiveLoans(val maxActiveLoans: Int) : CreditDeclineReason
}
