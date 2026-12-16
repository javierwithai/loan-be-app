package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.CreatePaymentPlanRequest
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.springframework.stereotype.Component

/**
 * Checks that a request to create a payment plan can be read: every field is there. The rules about the values are the
 * domain's (ARCHITECTURE.md, CONTROLLERS).
 */
@Component
class CreatePaymentPlanRequestValidator {

    /** @throws ValidationException listing every missing field */
    fun validate(request: CreatePaymentPlanRequest) {
        val fields = listOf(
            "code" to request.code,
            "name" to request.name,
            "installments" to request.installments,
            "frequency" to request.frequency,
            "aprBasisPoints" to request.aprBasisPoints,
            "minAmount" to request.minAmount,
            "maxAmount" to request.maxAmount,
        )
        val missing = fields
            .filter { (_, value) -> value == null }
            .map { (field, _) -> FieldViolation(Subject.PAYMENT_PLAN, field, FieldViolation.Code.REQUIRED) }
        if (missing.isNotEmpty()) {
            throw ValidationException(missing)
        }
    }
}
