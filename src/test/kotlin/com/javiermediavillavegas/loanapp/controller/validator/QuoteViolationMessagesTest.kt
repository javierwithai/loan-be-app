package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the sentences a user reads for the problems of a loan quote request. */
class QuoteViolationMessagesTest {

    private fun messageOf(field: String, code: Code) = FieldViolation(Subject.QUOTE, field, code).message

    @Test
    fun aDateInThePastSaysItCannotBeInThePast() {
        assertThat(messageOf("startDate", Code.NOT_IN_THE_PAST)).isEqualTo("The start date cannot be in the past.")
    }

    @Test
    fun aMissingPlanSaysToEnterThePaymentPlan() {
        assertThat(messageOf("plan", Code.REQUIRED)).isEqualTo("Enter the payment plan.")
    }

    @Test
    fun aStartDateThatIsNotADateSaysToChooseAValidOne() {
        assertThat(messageOf("startDate", Code.INVALID)).isEqualTo("Choose a valid start date.")
    }
}
