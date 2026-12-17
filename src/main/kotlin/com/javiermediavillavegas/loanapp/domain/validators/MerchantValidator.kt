package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import org.springframework.stereotype.Component

/** The rules about the values of a merchant. */
@Component
class MerchantValidator {

    /** The problems of the values, without throwing, so that a service can join them with those of other validators. */
    fun violations(values: MerchantValues): List<DomainViolation> = listOfNotNull(nameViolation("name", values.name))

    fun validate(values: MerchantValues) {
        val violations = violations(values)
        if (violations.isNotEmpty()) {
            throw ValidationFailedException(Subject.MERCHANT, violations)
        }
    }
}
