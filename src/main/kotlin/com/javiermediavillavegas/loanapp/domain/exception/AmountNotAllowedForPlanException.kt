package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when an amount is below the minimum or above the maximum purchase of a payment plan. Amounts in cents. */
class AmountNotAllowedForPlanException(val code: String, val minAmount: Long, val maxAmount: Long) :
    DomainException(
        "The amount is outside the limits of payment plan $code: $minAmount to $maxAmount cents."
    )
