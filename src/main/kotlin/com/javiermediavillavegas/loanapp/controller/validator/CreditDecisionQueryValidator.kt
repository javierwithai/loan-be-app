package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.CreditDecisionQuery
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.springframework.stereotype.Component

/**
 * Reads the query of a credit decision, which arrives as text so that the messages are ours and not Spring's: `amount`
 * is required and is a whole number of cents. The rule about its value (greater than 0) is the domain's.
 */
@Component
class CreditDecisionQueryValidator {

    /** @throws ValidationException if the amount is missing or cannot be read */
    fun read(amount: String?): CreditDecisionQuery {
        val violation = when {
            amount.isNullOrBlank() -> FieldViolation.Code.REQUIRED
            amount.toLongOrNull() == null -> FieldViolation.Code.NOT_A_NUMBER
            else -> null
        }
        if (violation != null) {
            throw ValidationException(listOf(FieldViolation(Subject.CREDIT_DECISION, "amount", violation)))
        }
        return CreditDecisionQuery(amount!!.toLong())
    }
}
