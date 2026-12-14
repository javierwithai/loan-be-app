package com.javiermediavillavegas.loanapp.controller.validator

/**
 * Thrown by validators when a request is not valid. Carries every problem found, not only the first one. Mapped to a
 * 400 VALIDATION_FAILED response by the controller's exception handler.
 */
class ValidationException(violations: List<FieldViolation>) : RuntimeException("Invalid request: $violations") {

    val violations: List<FieldViolation> = violations.toList()

    init {
        require(violations.isNotEmpty()) { "A validation failure needs at least one violation" }
    }
}
