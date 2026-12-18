package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the sentences a user reads for the problems of a loan. */
class LoanViolationMessagesTest {

    private fun messageOf(field: String, code: Code, params: Map<String, Any> = emptyMap()) =
        FieldViolation(Subject.LOAN, field, code, params).message

    @Test
    fun aMissingMerchantAsksToChooseOne() {
        assertThat(messageOf("merchantId", Code.REQUIRED)).isEqualTo("Choose a merchant.")
    }

    @Test
    fun aMerchantThatIsNotANumberSaysSo() {
        assertThat(messageOf("merchantId", Code.NOT_A_NUMBER)).isEqualTo("The merchant must be a number.")
    }

    @Test
    fun aMissingAmountAsksForThePurchaseAmount() {
        assertThat(messageOf("amount", Code.REQUIRED)).isEqualTo("Enter the purchase amount.")
    }

    @Test
    fun anAmountThatCannotBeReadAsANumberSaysSo() {
        assertThat(messageOf("amount", Code.INVALID)).isEqualTo("The purchase amount must be a number.")
        assertThat(messageOf("amount", Code.NOT_A_NUMBER)).isEqualTo("The purchase amount must be a number.")
    }

    @Test
    fun anAmountThatIsNotGreaterThanZeroSaysTheLimitInDollars() {
        assertThat(messageOf("amount", Code.NOT_GREATER_THAN, mapOf("limit" to 0)))
            .isEqualTo("The purchase amount must be greater than $0.00.")
    }

    @Test
    fun aMissingPlanAsksForThePaymentPlan() {
        assertThat(messageOf("plan", Code.REQUIRED)).isEqualTo("Enter the payment plan.")
    }

    @Test
    fun aStartDateThatIsNotADateAsksToChooseAValidOne() {
        assertThat(messageOf("startDate", Code.INVALID)).isEqualTo("Choose a valid start date.")
    }

    @Test
    fun aStartDateInThePastSaysSo() {
        assertThat(messageOf("startDate", Code.NOT_IN_THE_PAST)).isEqualTo("The start date cannot be in the past.")
    }

    @Test
    fun theUserAndTheLoanOfAPathAreCalledByTheirNames() {
        assertThat(messageOf("userId", Code.NOT_A_NUMBER)).isEqualTo("The user must be a number.")
        assertThat(messageOf("loanId", Code.NOT_A_NUMBER)).isEqualTo("The loan must be a number.")
    }
}
