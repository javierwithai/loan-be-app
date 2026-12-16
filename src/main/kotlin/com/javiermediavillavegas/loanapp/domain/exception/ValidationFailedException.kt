package com.javiermediavillavegas.loanapp.domain.exception

/**
 * Thrown by the validators when values break the rules of the domain. Carries every problem found, not only the first
 * one. Mapped to a 400 VALIDATION_FAILED response by the controller's exception handler.
 */
class ValidationFailedException(val subject: Subject, violations: List<DomainViolation>) :
    DomainException("Invalid values: ${violations.joinToString { "${it.property}: ${it.rule}" }}") {

    val violations: List<DomainViolation> = violations.toList()

    init {
        require(violations.isNotEmpty()) { "A validation failure needs at least one violation" }
    }
}
