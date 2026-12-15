package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when an amount is so small for a plan that an installment would not pay any of the purchase. */
class AmountTooSmallForPlanException(val code: String) :
    DomainException("The amount is too small to be split with payment plan $code.")
