package com.javiermediavillavegas.loanapp.domain.exception

import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test of [ValidationFailedException]: a validation failure always reports at least one problem. */
class ValidationFailedExceptionTest {

    private val installments = DomainViolation("installments", ViolationRule.OUT_OF_RANGE, mapOf("min" to 1, "max" to 60))
    private val name = DomainViolation("name", ViolationRule.BLANK)

    @Test
    fun rejectsAnEmptyListOfViolations() {
        val noViolations = emptyList<DomainViolation>()

        assertThatThrownBy { ValidationFailedException(Subject.PAYMENT_PLAN, noViolations) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("A validation failure needs at least one violation")
    }

    @Test
    fun keepsTheViolationsItWasGivenInTheirOrder() {
        val exception = ValidationFailedException(Subject.PAYMENT_PLAN, listOf(installments, name))

        assertThat(exception.violations).containsExactly(installments, name)
    }

    @Test
    fun isNotAffectedWhenTheGivenListChangesLater() {
        val given = mutableListOf(installments)
        val exception = ValidationFailedException(Subject.PAYMENT_PLAN, given)

        given.add(name)

        assertThat(exception.violations).containsExactly(installments)
    }

    @Test
    fun itsMessageListsEveryViolation() {
        val exception = ValidationFailedException(Subject.PAYMENT_PLAN, listOf(installments, name))

        assertThat(exception).hasMessage(
            "Invalid values: installments: OUT_OF_RANGE, name: BLANK"
        )
    }
}
