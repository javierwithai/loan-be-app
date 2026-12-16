package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.QuoteQuery
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import java.time.LocalDate
import java.time.format.DateTimeParseException
import org.springframework.stereotype.Component

/**
 * Reads the query of a loan quote, which arrives as text so that every problem is reported together and the messages
 * are ours and not Spring's: `amount` and `plan` are required, `amount` is a whole number of cents and `startDate` is
 * a date written `yyyy-mm-dd`. The rules about the values (greater than 0, not in the past) are the domain's.
 */
@Component
class QuoteQueryValidator {

    /** @throws ValidationException with every value that is missing or cannot be read, in the order of the query */
    fun read(amount: String?, plan: String?, startDate: String?): QuoteQuery {
        val violations = mutableListOf<FieldViolation>()

        val cents = amount?.takeIf { it.isNotBlank() }?.toLongOrNull()
        when {
            amount.isNullOrBlank() -> violations += FieldViolation(
                Subject.QUOTE, "amount", FieldViolation.Code.REQUIRED
            )
            cents == null -> violations += FieldViolation(Subject.QUOTE, "amount", FieldViolation.Code.NOT_A_NUMBER)
        }

        if (plan.isNullOrBlank()) {
            violations += FieldViolation(Subject.QUOTE, "plan", FieldViolation.Code.REQUIRED)
        }

        val date = startDate?.let(::dateOrNull)
        if (startDate != null && date == null) {
            violations += FieldViolation(Subject.QUOTE, "startDate", FieldViolation.Code.INVALID)
        }

        if (violations.isNotEmpty()) {
            throw ValidationException(violations)
        }
        return QuoteQuery(cents!!, plan!!, date)
    }

    private fun dateOrNull(text: String): LocalDate? =
        try {
            LocalDate.parse(text)
        } catch (_: DateTimeParseException) {
            null
        }
}
