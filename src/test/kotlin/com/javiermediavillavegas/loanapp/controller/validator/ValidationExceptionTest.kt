package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test of [ValidationException]: a validation failure always reports at least one problem. */
class ValidationExceptionTest {

    @Test
    fun rejectsAnEmptyListOfViolations() {
        val noViolations = emptyList<FieldViolation>()

        assertThatThrownBy { ValidationException(noViolations) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("A validation failure needs at least one violation")
    }

    @Test
    fun keepsTheViolationsItWasGiven() {
        val violation = FieldViolation(Subject.REQUEST, "title", FieldViolation.Code.REQUIRED)

        val exception = ValidationException(listOf(violation))

        assertThat(exception.violations).containsExactly(violation)
    }
}
