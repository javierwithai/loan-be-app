package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when a quote is asked for a payment plan that is retired. */
class PaymentPlanRetiredException(val code: String) : DomainException("Payment plan $code is retired.")
