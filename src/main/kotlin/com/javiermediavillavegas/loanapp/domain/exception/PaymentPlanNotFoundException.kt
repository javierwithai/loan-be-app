package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when no payment plan has the given id. */
class PaymentPlanNotFoundException(val planId: Long) : RuntimeException("Payment plan $planId does not exist.")
