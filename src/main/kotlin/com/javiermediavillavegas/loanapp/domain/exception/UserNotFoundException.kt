package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when no user has the given id. */
class UserNotFoundException(val userId: Long) : DomainException("User $userId does not exist.")
