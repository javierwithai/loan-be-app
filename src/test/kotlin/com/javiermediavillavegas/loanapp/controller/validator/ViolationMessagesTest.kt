package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the sentence a user reads for each problem ([FieldViolation.message], from [ViolationMessages]). */
class ViolationMessagesTest {

    private fun messageOf(
        field: String,
        code: Code,
        params: Map<String, Any> = emptyMap(),
        subject: Subject = Subject.PAYMENT_PLAN,
    ) = FieldViolation(subject, field, code, params).message

    @Test
    fun everyRuleOfTheDomainHasACodeWithTheSameName() {
        val codes = Code.entries.map { it.name }

        assertThat(ViolationRule.entries.map { it.name }).isSubsetOf(codes)
    }

    @Test
    fun aMissingFieldSaysToEnterItUsingThePersonsWordForIt() {
        assertThat(messageOf("aprBasisPoints", Code.REQUIRED)).isEqualTo("Enter the interest rate.")
    }

    @Test
    fun aBlankFieldSaysToEnterItToo() {
        assertThat(messageOf("name", Code.BLANK)).isEqualTo("Enter the plan name.")
    }

    @Test
    fun aValueThatShouldBeANumberSaysSo() {
        assertThat(messageOf("amount", Code.NOT_A_NUMBER)).isEqualTo("The purchase amount must be a number.")
    }

    @Test
    fun aValueThatIsNotValidSaysToChooseAValidOne() {
        assertThat(messageOf("frequency", Code.INVALID)).isEqualTo("Choose a valid payment frequency.")
    }

    @Test
    fun aValueThatIsNotAmongTheAllowedOnesSaysToChooseAValidOne() {
        val params = mapOf("allowed" to listOf("ACTIVE", "ALL"))

        assertThat(messageOf("status", Code.NOT_ALLOWED, params)).isEqualTo("Choose a valid plan status.")
    }

    @Test
    fun aPlanCodeThatIsNotWrittenAsRequiredExplainsHowToWriteIt() {
        assertThat(messageOf("code", Code.INVALID_FORMAT)).isEqualTo(
            "The plan code must start with a capital letter and use only capital letters, digits and _."
        )
    }

    @Test
    fun anyOtherFieldWithTheWrongFormatSaysSo() {
        assertThat(messageOf("name", Code.INVALID_FORMAT)).isEqualTo("The plan name has an invalid format.")
    }

    @Test
    fun aTooLongValueSaysTheLimit() {
        assertThat(messageOf("name", Code.TOO_LONG, mapOf("max" to 100)))
            .isEqualTo("The plan name can have at most 100 characters.")
    }

    @Test
    fun theRateIsShownAsAPercentageNotAsBasisPoints() {
        assertThat(messageOf("aprBasisPoints", Code.OUT_OF_RANGE, mapOf("min" to 0, "max" to 3600)))
            .isEqualTo("The interest rate must be between 0% and 36%.")
    }

    @Test
    fun aRateThatIsNotWholeKeepsItsDecimals() {
        assertThat(messageOf("aprBasisPoints", Code.OUT_OF_RANGE, mapOf("min" to 150, "max" to 3600)))
            .isEqualTo("The interest rate must be between 1.5% and 36%.")
    }

    @Test
    fun otherRangesAreShownAsTheyAre() {
        assertThat(messageOf("installments", Code.OUT_OF_RANGE, mapOf("min" to 1, "max" to 60)))
            .isEqualTo("The number of installments must be between 1 and 60.")
    }

    @Test
    fun moneyIsShownInDollarsNotInCents() {
        assertThat(messageOf("minAmount", Code.NOT_GREATER_THAN, mapOf("limit" to 0)))
            .isEqualTo("The minimum purchase must be greater than \$0.00.")
    }

    @Test
    fun aMoneyLimitHasItsThousandsSeparated() {
        assertThat(messageOf("amount", Code.NOT_GREATER_THAN, mapOf("limit" to 500000)))
            .isEqualTo("The purchase amount must be greater than \$5,000.00.")
    }

    @Test
    fun aLimitOfAFieldThatIsNotMoneyIsShownAsItIs() {
        assertThat(messageOf("installments", Code.NOT_GREATER_THAN, mapOf("limit" to 1)))
            .isEqualTo("The number of installments must be greater than 1.")
    }

    @Test
    fun aValueThatMustBeGreaterThanAnotherFieldNamesItWithThePersonsWords() {
        assertThat(messageOf("maxAmount", Code.NOT_GREATER_THAN_FIELD, mapOf("field" to "minAmount")))
            .isEqualTo("The maximum purchase must be greater than the minimum purchase.")
    }

    @Test
    fun aFieldNobodyNamedYetIsCalledByItsApiName() {
        assertThat(messageOf("lines", Code.REQUIRED, subject = Subject.REQUEST)).isEqualTo("Enter the lines.")
    }

    @Test
    fun aMissingOrWrongUserHeaderAsksToSignInAgainWithoutNamingTheHeader() {
        val expected = "We could not tell who you are. Please sign in again."

        assertThat(messageOf("Requesting-User-Id", Code.REQUIRED, subject = Subject.REQUEST)).isEqualTo(expected)
        assertThat(messageOf("Requesting-User-Id", Code.NOT_A_NUMBER, subject = Subject.REQUEST)).isEqualTo(expected)
    }

    @Test
    fun aBodyThatCannotBeReadSaysSoWhateverTheCode() {
        val expected = "We could not read your request. Please try again."

        assertThat(messageOf("<body>", Code.REQUIRED, subject = Subject.REQUEST)).isEqualTo(expected)
        assertThat(messageOf("<body>", Code.MALFORMED, subject = Subject.REQUEST)).isEqualTo(expected)
        assertThat(messageOf("<body>", Code.INVALID, subject = Subject.REQUEST)).isEqualTo(expected)
    }

    @Test
    fun aMalformedValueOfAnyOtherFieldSaysTheSame() {
        assertThat(messageOf("name", Code.MALFORMED)).isEqualTo("We could not read your request. Please try again.")
    }
}
