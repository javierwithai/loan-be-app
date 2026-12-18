package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.CreateLoanRequest
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeParseException
import org.springframework.stereotype.Component

/**
 * Checks that a request to create a loan can be read: the merchant, the amount and the plan are there, the amount is a
 * whole number of cents and the start date, when there is one, is a date written `yyyy-mm-dd`. The rules about the
 * values (greater than 0, not in the past) are the domain's (ARCHITECTURE.md, CONTROLLERS).
 */
@Component
class CreateLoanRequestValidator {

    /** @throws ValidationException with every problem, in the order of the request */
    fun validate(request: CreateLoanRequest) {
        val violations = listOfNotNull(
            if (request.merchantId == null) violation("merchantId", FieldViolation.Code.REQUIRED) else null,
            amountViolation(request.amount),
            if (request.plan.isNullOrBlank()) violation("plan", FieldViolation.Code.REQUIRED) else null,
            if (request.startDate != null && !isDate(request.startDate)) {
                violation("startDate", FieldViolation.Code.INVALID)
            } else {
                null
            },
        )
        if (violations.isNotEmpty()) {
            throw ValidationException(violations)
        }
    }

    private fun amountViolation(amount: BigDecimal?): FieldViolation? =
        when {
            amount == null -> violation("amount", FieldViolation.Code.REQUIRED)
            !isWholeNumberOfCents(amount) -> violation("amount", FieldViolation.Code.INVALID)
            else -> null
        }

    /** Whole, and small enough to be a number of cents: 10.5 and 1e30 are not. */
    private fun isWholeNumberOfCents(amount: BigDecimal): Boolean =
        amount.stripTrailingZeros().scale() <= 0 && amount.toBigInteger().bitLength() < Long.SIZE_BITS

    private fun isDate(text: String): Boolean =
        try {
            LocalDate.parse(text)
            true
        } catch (_: DateTimeParseException) {
            false
        }

    private fun violation(field: String, code: FieldViolation.Code) = FieldViolation(Subject.LOAN, field, code)
}
