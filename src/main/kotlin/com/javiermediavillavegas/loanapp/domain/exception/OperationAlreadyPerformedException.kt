package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when the request key of an operation was already used by one that was done. It does not carry the key. */
class OperationAlreadyPerformedException : DomainException("The operation has already been performed.")
