package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.UserValues
import org.springframework.stereotype.Component

/**
 * The rules about the values of a user. Reports every problem at once, in the order of the user's fields, as one
 * [ValidationFailedException].
 */
@Component
class UserValidator {

    fun validate(values: UserValues) {
        val violations = listOfNotNull(
            nameViolation("firstName", values.firstName),
            nameViolation("lastName", values.lastName),
            ageViolation(values.age),
            emailViolation(values.email),
        )
        if (violations.isNotEmpty()) {
            throw ValidationFailedException(Subject.USER, violations)
        }
    }

    private fun ageViolation(age: Int): DomainViolation? =
        when {
            age < MIN_AGE -> DomainViolation("age", ViolationRule.AT_LEAST, mapOf("min" to MIN_AGE))
            age > MAX_AGE -> DomainViolation("age", ViolationRule.AT_MOST, mapOf("max" to MAX_AGE))
            else -> null
        }

    private fun emailViolation(email: String): DomainViolation? =
        when {
            email.isBlank() -> DomainViolation("email", ViolationRule.BLANK)
            hasEmoji(email) -> DomainViolation("email", ViolationRule.HAS_EMOJI)
            email.length > MAX_EMAIL_LENGTH || !EMAIL_FORMAT.matches(email) ->
                DomainViolation("email", ViolationRule.INVALID_FORMAT)

            else -> null
        }

    private companion object {
        const val MIN_AGE = 18
        const val MAX_AGE = 120
        const val MAX_EMAIL_LENGTH = 254

        /** Something, an @, and a domain with a dot, with no spaces: the rest is the mail server's business. */
        val EMAIL_FORMAT = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")
    }
}
