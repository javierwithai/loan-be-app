package com.javiermediavillavegas.loanapp.controller.validator

import org.springframework.stereotype.Component

/**
 * Checks that the query to list payment plans can be read: `status` is one of the two values the API knows, and the
 * operator header is there when it is needed (to see the retired plans too). It gets `status` as text so the message
 * is ours and not Spring's generic one for an enum. The rules about the amount are the domain's.
 */
@Component
class ListPaymentPlansQueryValidator {

    /** @throws ValidationException if `status` is not `ACTIVE` or `ALL`, or it is `ALL` and there is no operator */
    fun validate(status: String?, operatorId: Long?) {
        val violation = when {
            status != null && status !in STATUSES ->
                FieldViolation("status", FieldViolation.Code.INVALID, "Must be ACTIVE or ALL.")

            status == ALL && operatorId == null ->
                FieldViolation("Requesting-Operator-Id", FieldViolation.Code.REQUIRED, "Header is required.")

            else -> null
        }
        if (violation != null) {
            throw ValidationException(listOf(violation))
        }
    }

    companion object {
        /** The value of `status` that asks for the retired plans too. */
        const val ALL = "ALL"

        private val STATUSES = setOf("ACTIVE", ALL)
    }
}
