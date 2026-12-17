package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.RegisterUserRequest
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import java.math.BigDecimal
import org.springframework.stereotype.Component

/**
 * Checks that a request to register a user can be read: every field is there and the age is a whole number, so that
 * 18.5 is refused instead of being read as 18. The rules about the values are the domain's (ARCHITECTURE.md,
 * CONTROLLERS).
 */
@Component
class RegisterUserRequestValidator {

    /** @throws ValidationException listing every missing field, and the age if it has decimals */
    fun validate(request: RegisterUserRequest) {
        val fields = listOf(
            "id" to request.id,
            "firstName" to request.firstName,
            "lastName" to request.lastName,
            "age" to request.age,
            "email" to request.email,
        )
        val missing = fields
            .filter { (_, value) -> value == null }
            .map { (field, _) -> FieldViolation(Subject.USER, field, FieldViolation.Code.REQUIRED) }
        val age = request.age
        val decimals = if (age != null && !isWhole(age)) {
            listOf(FieldViolation(Subject.USER, "age", FieldViolation.Code.INVALID))
        } else {
            emptyList()
        }
        val violations = missing + decimals
        if (violations.isNotEmpty()) {
            throw ValidationException(violations)
        }
    }

    private fun isWhole(number: BigDecimal): Boolean = number.stripTrailingZeros().scale() <= 0
}
