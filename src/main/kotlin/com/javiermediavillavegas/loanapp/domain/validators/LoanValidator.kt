package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.LoanValues
import java.time.LocalDate
import org.springframework.stereotype.Component

/** The rules about the values a loan is asked for with. */
@Component
class LoanValidator {

    /**
     * The problems of the [values], without throwing, so that a service can join them with those of other validators.
     * [today] is the day the request arrives.
     */
    fun violations(values: LoanValues, today: LocalDate): List<DomainViolation> = listOfNotNull(
        if (values.amount <= 0) {
            DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))
        } else {
            null
        },
        if (values.startDate != null && values.startDate.isBefore(today)) {
            DomainViolation("startDate", ViolationRule.NOT_IN_THE_PAST)
        } else {
            null
        },
    )

    /**
     * The amount must be greater than 0, and the start date, when there is one, must not be before [today]. Every
     * problem is reported, not only the first.
     *
     * @throws ValidationFailedException with a violation for each value that breaks a rule
     */
    fun validate(values: LoanValues, today: LocalDate) {
        val violations = violations(values, today)
        if (violations.isNotEmpty()) {
            throw ValidationFailedException(Subject.LOAN, violations)
        }
    }
}
