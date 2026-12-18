package com.javiermediavillavegas.loanapp.controller.validator

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonInclude
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.validators.IdempotencyKeyValidator

/**
 * One problem found in a request (ARCHITECTURE.md, ERRORS).
 *
 * @param subject what the field belongs to; it only chooses the words, and is not sent to the client
 * @param field the name as the client sent it: a JSON property, a query parameter or a header
 * @param code the kind of rule that failed, for clients to react to
 * @param params the rule's limits in API units (basis points, cents), when it has any
 */
data class FieldViolation(
    @get:JsonIgnore val subject: Subject,
    val field: String,
    val code: Code,
    @get:JsonInclude(JsonInclude.Include.NON_EMPTY) val params: Map<String, Any> = emptyMap(),
) {

    /** A sentence a user can read as it is: it never names an API field and it uses a person's units. */
    val message: String get() = ViolationMessages.of(this)

    /** The kind of rule that failed. Validators add codes here when they need new ones. */
    enum class Code {
        /** A value is missing. */
        REQUIRED,

        /** A value has a wrong type or is not one that exists, and no rule says more. */
        INVALID,

        /** A number was expected. */
        NOT_A_NUMBER,

        /** Only some values are allowed: `allowed`. */
        NOT_ALLOWED,

        /** The request body could not be read at all, e.g. it is not valid JSON. */
        MALFORMED,

        // The rules of the domain (ViolationRule), with the same names.
        INVALID_FORMAT,
        TOO_LONG,
        BLANK,
        OUT_OF_RANGE,
        NOT_GREATER_THAN,
        NOT_GREATER_THAN_FIELD,
        NOT_IN_THE_PAST,
        HAS_EMOJI,
        AT_LEAST,
        AT_MOST,
    }

    companion object {
        /**
         * A problem of the domain as the client sees it: its rule is the [Code] with the same name, and its property is
         * the name the client sent (the request key travels in a header).
         */
        fun of(subject: Subject, violation: DomainViolation): FieldViolation {
            val field = when (violation.property) {
                IdempotencyKeyValidator.PROPERTY -> ViolationMessages.IDEMPOTENCY_KEY_FIELD
                else -> violation.property
            }
            return FieldViolation(subject, field, Code.valueOf(violation.rule.name), violation.params)
        }
    }
}
