package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [PaymentPlanFilterValidator]: the amount used to look for plans. */
class PaymentPlanFilterValidatorTest {

    private val validator = PaymentPlanFilterValidator()

    @Test
    fun acceptsNoAmount() {
        assertThatCode { validator.validate(null) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsAnAmountOfOneCent() {
        assertThatCode { validator.validate(1) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsAnAmountOfZero() {
        val exception = catchThrowableOfType(ValidationFailedException::class.java) { validator.validate(0) }

        assertThat(exception.violations)
            .containsExactly(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0)))
    }

    @Test
    fun rejectsANegativeAmount() {
        val exception = catchThrowableOfType(ValidationFailedException::class.java) { validator.validate(-5) }

        assertThat(exception.violations)
            .containsExactly(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0)))
    }
}
