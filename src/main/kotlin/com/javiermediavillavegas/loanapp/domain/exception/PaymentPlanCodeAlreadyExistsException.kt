package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when a payment plan is created with a code that another plan, retired or not, already has. */
class PaymentPlanCodeAlreadyExistsException(val code: String) :
    RuntimeException("A payment plan with code $code already exists.")
