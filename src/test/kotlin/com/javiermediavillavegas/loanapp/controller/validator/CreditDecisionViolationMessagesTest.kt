package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the sentences a user reads for the problems of a credit decision. */
class CreditDecisionViolationMessagesTest {

    private fun messageOf(field: String, code: Code, params: Map<String, Any> = emptyMap()) =
        FieldViolation(Subject.CREDIT_DECISION, field, code, params).message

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
    fun theUserOfAPathIsCalledByItsName() {
        assertThat(messageOf("userId", Code.NOT_A_NUMBER)).isEqualTo("The user must be a number.")
    }
}
