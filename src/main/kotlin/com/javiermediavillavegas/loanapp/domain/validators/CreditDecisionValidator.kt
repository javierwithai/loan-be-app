package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionValues
import org.springframework.stereotype.Component

/** The rules about the values a credit decision is asked for with. */
@Component
class CreditDecisionValidator {

    /**
     * The amount must be greater than 0.
     *
     * @throws ValidationFailedException with a violation for the amount if it breaks the rule
     */
    fun validate(values: CreditDecisionValues) {
        if (values.amount <= 0) {
            throw ValidationFailedException(
                Subject.CREDIT_DECISION,
                listOf(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))),
            )
        }
    }
}
