package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import org.springframework.stereotype.Component

/**
 * The rules about a request key. It gives its problems and does not throw, so a service can join them with those of
 * other validators. Only the first rule that fails is reported.
 */
@Component
class IdempotencyKeyValidator {

    fun violations(key: String): List<DomainViolation> =
        listOfNotNull(
            when {
                key.isBlank() -> DomainViolation(PROPERTY, ViolationRule.BLANK)
                // In characters, as the database counts them: an emoji is two UTF-16 units but one character.
                key.codePointCount(0, key.length) > MAX_LENGTH ->
                    DomainViolation(PROPERTY, ViolationRule.TOO_LONG, mapOf("max" to MAX_LENGTH))

                else -> null
            },
        )

    companion object {
        /** The name of the key in the problems it reports. */
        const val PROPERTY = "idempotencyKey"
        private const val MAX_LENGTH = 64
    }
}
