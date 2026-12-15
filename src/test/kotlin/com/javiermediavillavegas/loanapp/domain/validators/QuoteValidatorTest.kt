package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [QuoteValidator]: the amount and the start date of a loan quote. */
class QuoteValidatorTest {

    private val validator = QuoteValidator()
    private val today = LocalDate.of(2026, 12, 15)

    private val amountNotGreaterThanZero =
        DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))
    private val startDateInThePast = DomainViolation("startDate", ViolationRule.NOT_IN_THE_PAST)

    private fun violationsOf(amount: Long, startDate: LocalDate?) =
        catchThrowableOfType(ValidationFailedException::class.java) { validator.validate(amount, startDate, today) }
            .violations

    @Test
    fun acceptsAnAmountOfOneCentAndNoStartDate() {
        assertThatCode { validator.validate(1, null, today) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsAStartDateOfToday() {
        assertThatCode { validator.validate(10000, today, today) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsAStartDateInTheFuture() {
        assertThatCode { validator.validate(10000, LocalDate.of(2030, 1, 1), today) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsAnAmountOfZero() {
        assertThat(violationsOf(0, null)).containsExactly(amountNotGreaterThanZero)
    }

    @Test
    fun rejectsANegativeAmount() {
        assertThat(violationsOf(-5, null)).containsExactly(amountNotGreaterThanZero)
    }

    @Test
    fun rejectsAStartDateOfYesterday() {
        assertThat(violationsOf(10000, today.minusDays(1))).containsExactly(startDateInThePast)
    }

    @Test
    fun rejectsAStartDateOfLongAgo() {
        assertThat(violationsOf(10000, LocalDate.of(2020, 1, 1))).containsExactly(startDateInThePast)
    }

    @Test
    fun reportsBothProblemsAtOnceWhenTheAmountAndTheStartDateAreWrong() {
        assertThat(violationsOf(0, today.minusDays(1)))
            .containsExactly(amountNotGreaterThanZero, startDateInThePast)
    }
}
