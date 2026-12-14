package com.javiermediavillavegas.loanapp.domain.exception

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test of [ValidationFailedException]: a validation failure always reports at least one problem. */
class ValidationFailedExceptionTest {

    private val installments = DomainViolation("installments", "Must be between 1 and 60.")
    private val name = DomainViolation("name", "Must not be blank.")

    @Test
    fun rejectsAnEmptyListOfViolations() {
        val noViolations = emptyList<DomainViolation>()

        assertThatThrownBy { ValidationFailedException(noViolations) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("A validation failure needs at least one violation")
    }

    @Test
    fun keepsTheViolationsItWasGivenInTheirOrder() {
        val exception = ValidationFailedException(listOf(installments, name))

        assertThat(exception.violations).containsExactly(installments, name)
    }

    @Test
    fun isNotAffectedWhenTheGivenListChangesLater() {
        val given = mutableListOf(installments)
        val exception = ValidationFailedException(given)

        given.add(name)

        assertThat(exception.violations).containsExactly(installments)
    }

    @Test
    fun itsMessageListsEveryViolation() {
        val exception = ValidationFailedException(listOf(installments, name))

        assertThat(exception).hasMessage(
            "Invalid values: installments: Must be between 1 and 60., name: Must not be blank."
        )
    }
}
