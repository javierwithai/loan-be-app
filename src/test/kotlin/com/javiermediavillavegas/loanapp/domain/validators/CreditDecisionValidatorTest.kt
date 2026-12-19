package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.ANAS_DECISION_VALUES
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionValues
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [CreditDecisionValidator]: the amount of a credit decision. */
class CreditDecisionValidatorTest {

    private val validator = CreditDecisionValidator()

    private val amountNotGreaterThanZero =
        DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))

    private fun failureOf(values: CreditDecisionValues) =
        catchThrowableOfType(ValidationFailedException::class.java) { validator.validate(values) }

    @Test
    fun acceptsAnAmountOfOneCent() {
        assertThatCode { validator.validate(ANAS_DECISION_VALUES.copy(amount = 1)) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsAnAmountOfOneHundredDollars() {
        assertThatCode { validator.validate(ANAS_DECISION_VALUES) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsAnAmountOfZero() {
        assertThat(failureOf(ANAS_DECISION_VALUES.copy(amount = 0)).violations)
            .containsExactly(amountNotGreaterThanZero)
    }

    @Test
    fun rejectsANegativeAmount() {
        assertThat(failureOf(ANAS_DECISION_VALUES.copy(amount = -5)).violations)
            .containsExactly(amountNotGreaterThanZero)
    }

    @Test
    fun aProblemIsAboutACreditDecision() {
        assertThat(failureOf(ANAS_DECISION_VALUES.copy(amount = 0)).subject).isEqualTo(Subject.CREDIT_DECISION)
    }
}
