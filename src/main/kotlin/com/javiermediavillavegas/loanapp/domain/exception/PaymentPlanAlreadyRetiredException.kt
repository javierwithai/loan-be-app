package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when a payment plan that is already retired is retired again. */
class PaymentPlanAlreadyRetiredException(val planId: Long) :
    RuntimeException("Payment plan $planId is already retired.")
