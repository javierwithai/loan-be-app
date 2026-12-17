package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.RetirePaymentPlanRequest
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.springframework.stereotype.Component

/**
 * Checks that a request to change a payment plan can be read: the API only supports retiring it, so `status` has to be
 * there and be `RETIRED`. This is a rule about what the request can mean, not about a plan's values.
 */
@Component
class RetirePaymentPlanRequestValidator {

    /** @throws ValidationException if `status` is missing or is not `RETIRED` */
    fun validate(request: RetirePaymentPlanRequest) {
        val violation = when (request.status) {
            null -> FieldViolation(Subject.PAYMENT_PLAN, "status", FieldViolation.Code.REQUIRED)
            RETIRED -> null
            else -> FieldViolation(
                Subject.PAYMENT_PLAN, "status", FieldViolation.Code.NOT_ALLOWED, mapOf("allowed" to listOf(RETIRED))
            )
        }
        if (violation != null) {
            throw ValidationException(listOf(violation))
        }
    }

    private companion object {
        const val RETIRED = "RETIRED"
    }
}
