package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when no payment plan has the given code. */
class PaymentPlanCodeNotFoundException(val code: String) : DomainException("No payment plan has code $code.")
