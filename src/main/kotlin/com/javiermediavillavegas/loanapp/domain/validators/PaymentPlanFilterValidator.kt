package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import org.springframework.stereotype.Component

/** The rules about the values used to look for payment plans. */
@Component
class PaymentPlanFilterValidator {

    /** The [amount], when there is one, must be greater than 0. */
    fun validate(amount: Long?) {
        if (amount != null && amount <= 0) {
            val violation = DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))
            throw ValidationFailedException(Subject.PAYMENT_PLAN, listOf(violation))
        }
    }
}
