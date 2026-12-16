package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when a user id that is already registered is registered again. */
class UserAlreadyRegisteredException(val userId: Long) : DomainException("User $userId is already registered.")
