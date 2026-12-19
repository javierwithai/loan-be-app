package com.javiermediavillavegas.loanapp.domain.exception

import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason

/**
 * Thrown when a loan is refused because the credit decision declined it. The exception carries every reason, not only
 * the first. It is the refusal of taking a loan: asking for a decision answers a decline with the decision itself.
 *
 * @param reasons every rule that failed, in the order of the rules; at least one
 */
class CreditDeclinedException(val userId: Long, val reasons: List<CreditDeclineReason>) :
    DomainException("The loan of user $userId was not approved.") {
    init {
        require(reasons.isNotEmpty()) { "A declined loan has at least one reason" }
    }
}
