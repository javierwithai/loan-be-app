package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when the requesting user is not allowed to perform an operation. */
class ForbiddenException : RuntimeException("The requesting user is not allowed to perform this operation.")
