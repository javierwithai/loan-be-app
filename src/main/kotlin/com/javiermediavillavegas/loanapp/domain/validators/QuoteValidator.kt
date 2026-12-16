package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import java.time.LocalDate
import org.springframework.stereotype.Component

/** The rules about the values a loan quote is asked with. */
@Component
class QuoteValidator {

    /**
     * The [amount] must be greater than 0, and the [startDate], when there is one, must not be before [today]. Every
     * problem is reported, not only the first.
     *
     * @throws ValidationFailedException with a violation for each value that breaks a rule
     */
    fun validate(amount: Long, startDate: LocalDate?, today: LocalDate) {
        val violations = listOfNotNull(
            if (amount <= 0) DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0)) else null,
            if (startDate != null && startDate.isBefore(today)) {
                DomainViolation("startDate", ViolationRule.NOT_IN_THE_PAST)
            } else {
                null
            },
        )
        if (violations.isNotEmpty()) {
            throw ValidationFailedException(Subject.QUOTE, violations)
        }
    }
}
