package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when no loan has the given id, or it belongs to another user. */
class LoanNotFoundException(val loanId: Long) : DomainException("Loan $loanId does not exist.")
