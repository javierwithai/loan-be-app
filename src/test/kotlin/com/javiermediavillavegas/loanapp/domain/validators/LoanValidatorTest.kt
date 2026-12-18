package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.ANAS_VALUES
import com.javiermediavillavegas.loanapp.domain.model.LoanValues
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [LoanValidator]: the amount and the start date of a loan. */
class LoanValidatorTest {

    private val validator = LoanValidator()
    private val today = LocalDate.of(2026, 12, 18)

    private val amountNotGreaterThanZero =
        DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))
    private val startDateInThePast = DomainViolation("startDate", ViolationRule.NOT_IN_THE_PAST)

    private fun failureOf(values: LoanValues) =
        catchThrowableOfType(ValidationFailedException::class.java) { validator.validate(values, today) }

    @Test
    fun acceptsAnAmountOfOneCentAndNoStartDate() {
        assertThatCode { validator.validate(ANAS_VALUES.copy(amount = 1, startDate = null), today) }
            .doesNotThrowAnyException()
    }

    @Test
    fun acceptsAStartDateOfToday() {
        assertThatCode { validator.validate(ANAS_VALUES.copy(startDate = today), today) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsAStartDateInTheFuture() {
        assertThatCode { validator.validate(ANAS_VALUES.copy(startDate = LocalDate.of(2030, 1, 1)), today) }
            .doesNotThrowAnyException()
    }

    @Test
    fun rejectsAnAmountOfZero() {
        assertThat(failureOf(ANAS_VALUES.copy(amount = 0)).violations).containsExactly(amountNotGreaterThanZero)
    }

    @Test
    fun rejectsANegativeAmount() {
        assertThat(failureOf(ANAS_VALUES.copy(amount = -5)).violations).containsExactly(amountNotGreaterThanZero)
    }

    @Test
    fun rejectsAStartDateOfYesterday() {
        val values = ANAS_VALUES.copy(startDate = today.minusDays(1))

        assertThat(failureOf(values).violations).containsExactly(startDateInThePast)
    }

    @Test
    fun reportsBothProblemsAtOnceWhenTheAmountAndTheStartDateAreWrong() {
        val values = ANAS_VALUES.copy(amount = 0, startDate = today.minusDays(1))

        assertThat(failureOf(values).violations).containsExactly(amountNotGreaterThanZero, startDateInThePast)
    }

    @Test
    fun aProblemIsAboutALoan() {
        assertThat(failureOf(ANAS_VALUES.copy(amount = 0)).subject).isEqualTo(Subject.LOAN)
    }

    @Test
    fun givesTheProblemsWithoutThrowingSoAServiceCanJoinThemWithOthers() {
        val values = ANAS_VALUES.copy(amount = 0, startDate = today.minusDays(1))

        assertThat(validator.violations(values, today)).containsExactly(amountNotGreaterThanZero, startDateInThePast)
    }

    @Test
    fun givesNoProblemsForValidValues() {
        assertThat(validator.violations(ANAS_VALUES, today)).isEmpty()
    }
}
