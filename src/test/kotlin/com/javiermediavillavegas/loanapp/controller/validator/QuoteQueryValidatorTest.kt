package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.QuoteQuery
import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [QuoteQueryValidator]: reading the text of the query of a loan quote. */
class QuoteQueryValidatorTest {

    private val validator = QuoteQueryValidator()

    private fun violationsOf(amount: String?, plan: String?, startDate: String?) =
        catchThrowableOfType(ValidationException::class.java) { validator.read(amount, plan, startDate) }.violations

    @Test
    fun readsTheThreeValues() {
        assertThat(validator.read("30000", "MONTHS_3", "2026-03-20"))
            .isEqualTo(QuoteQuery(30000, "MONTHS_3", LocalDate.of(2026, 3, 20)))
    }

    @Test
    fun theStartDateIsOptional() {
        assertThat(validator.read("30000", "MONTHS_3", null)).isEqualTo(QuoteQuery(30000, "MONTHS_3", null))
    }

    @Test
    fun thePlanIsKeptAsItWasWritten() {
        assertThat(validator.read("30000", "pay_in_4", null).plan).isEqualTo("pay_in_4")
    }

    @Test
    fun aNegativeAmountIsReadBecauseItsRuleIsTheDomains() {
        assertThat(validator.read("-5", "MONTHS_3", null).amount).isEqualTo(-5)
    }

    @Test
    fun aMissingAmountIsRequired() {
        assertThat(violationsOf(null, "MONTHS_3", null)).containsExactly(FieldViolation("amount", Code.REQUIRED))
    }

    @Test
    fun aBlankAmountIsRequired() {
        assertThat(violationsOf("  ", "MONTHS_3", null)).containsExactly(FieldViolation("amount", Code.REQUIRED))
    }

    @Test
    fun anAmountWithLettersIsNotANumber() {
        assertThat(violationsOf("abc", "MONTHS_3", null)).containsExactly(FieldViolation("amount", Code.NOT_A_NUMBER))
    }

    @Test
    fun anAmountWithDecimalsIsNotANumberBecauseItIsInWholeCents() {
        assertThat(violationsOf("100.50", "MONTHS_3", null))
            .containsExactly(FieldViolation("amount", Code.NOT_A_NUMBER))
    }

    @Test
    fun anAmountTooBigForAWholeNumberIsNotANumber() {
        assertThat(violationsOf("99999999999999999999", "MONTHS_3", null))
            .containsExactly(FieldViolation("amount", Code.NOT_A_NUMBER))
    }

    @Test
    fun aMissingPlanIsRequired() {
        assertThat(violationsOf("30000", null, null)).containsExactly(FieldViolation("plan", Code.REQUIRED))
    }

    @Test
    fun aBlankPlanIsRequired() {
        assertThat(violationsOf("30000", "", null)).containsExactly(FieldViolation("plan", Code.REQUIRED))
    }

    @Test
    fun aStartDateWrittenTheWrongWayIsInvalid() {
        assertThat(violationsOf("30000", "MONTHS_3", "15-12-2026"))
            .containsExactly(FieldViolation("startDate", Code.INVALID))
    }

    @Test
    fun aStartDateThatDoesNotExistIsInvalid() {
        assertThat(violationsOf("30000", "MONTHS_3", "2026-02-30"))
            .containsExactly(FieldViolation("startDate", Code.INVALID))
    }

    @Test
    fun anEmptyStartDateIsInvalid() {
        assertThat(violationsOf("30000", "MONTHS_3", ""))
            .containsExactly(FieldViolation("startDate", Code.INVALID))
    }

    @Test
    fun reportsEveryProblemAtOnceInTheOrderOfTheQuery() {
        assertThat(violationsOf("abc", null, "tomorrow")).containsExactly(
            FieldViolation("amount", Code.NOT_A_NUMBER),
            FieldViolation("plan", Code.REQUIRED),
            FieldViolation("startDate", Code.INVALID),
        )
    }
}
