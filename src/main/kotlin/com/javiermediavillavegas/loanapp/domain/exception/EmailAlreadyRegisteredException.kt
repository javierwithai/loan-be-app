package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when another user has the email. It does not carry it: it is personal data. */
class EmailAlreadyRegisteredException : DomainException("That email address is already registered.")
