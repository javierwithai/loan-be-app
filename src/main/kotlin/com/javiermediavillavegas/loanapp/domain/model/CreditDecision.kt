package com.javiermediavillavegas.loanapp.domain.model

/**
 * Whether a user can take a loan for an amount, and why not when they cannot. It is worked out each time it is asked
 * for and never stored.
 *
 * @param amount the purchase asked for, in cents
 * @param reasons every rule that failed, in the order of the rules; empty when it is approved
 */
data class CreditDecision(
    val userId: Long,
    val amount: Long,
    val reasons: List<CreditDeclineReason>,
) {
    /** Approved when no rule failed. */
    val result: CreditDecisionResult
        get() = if (reasons.isEmpty()) CreditDecisionResult.APPROVED else CreditDecisionResult.DECLINED
}
