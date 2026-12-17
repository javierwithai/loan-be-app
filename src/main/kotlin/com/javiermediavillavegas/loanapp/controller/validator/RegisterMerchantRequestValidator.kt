package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.RegisterMerchantRequest
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.springframework.stereotype.Component

/** Checks that a request to register a merchant can be read: the name is there. The rules are the domain's. */
@Component
class RegisterMerchantRequestValidator {

    /** @throws ValidationException if the name is missing */
    fun validate(request: RegisterMerchantRequest) {
        if (request.name == null) {
            throw ValidationException(listOf(FieldViolation(Subject.MERCHANT, "name", FieldViolation.Code.REQUIRED)))
        }
    }
}
