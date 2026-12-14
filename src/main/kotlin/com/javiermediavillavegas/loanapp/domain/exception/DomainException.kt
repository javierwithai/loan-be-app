package com.javiermediavillavegas.loanapp.domain.exception

/**
 * The exceptions of the domain that the controller answers with a response of their own. They carry business data and
 * no HTTP information. The set is closed (sealed), so the exception handler has to deal with every one of them.
 */
sealed class DomainException(message: String) : RuntimeException(message)
