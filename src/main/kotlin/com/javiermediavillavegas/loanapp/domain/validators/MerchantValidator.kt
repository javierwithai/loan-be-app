package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import org.springframework.stereotype.Component

/** The rules about the values of a merchant. */
@Component
class MerchantValidator {

    fun validate(values: MerchantValues) {
        val violation = nameViolation("name", values.name)
        if (violation != null) {
            throw ValidationFailedException(Subject.MERCHANT, listOf(violation))
        }
    }
}
