package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.CreditDecisionQuery
import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [CreditDecisionQueryValidator]: reading the text of the query of a credit decision. */
class CreditDecisionQueryValidatorTest {

    private val validator = CreditDecisionQueryValidator()

    private val amountRequired = FieldViolation(Subject.CREDIT_DECISION, "amount", Code.REQUIRED)
    private val amountNotANumber = FieldViolation(Subject.CREDIT_DECISION, "amount", Code.NOT_A_NUMBER)

    private fun violationsOf(amount: String?) =
        catchThrowableOfType(ValidationException::class.java) { validator.read(amount) }.violations

    @Test
    fun readsTheAmountInCents() {
        assertThat(validator.read("10000")).isEqualTo(CreditDecisionQuery(10000))
    }

    @Test
    fun aNegativeAmountIsReadBecauseItsRuleIsTheDomains() {
        assertThat(validator.read("-5").amount).isEqualTo(-5)
    }

    @Test
    fun aZeroAmountIsReadBecauseItsRuleIsTheDomains() {
        assertThat(validator.read("0").amount).isEqualTo(0)
    }

    @Test
    fun aMissingAmountIsRequired() {
        assertThat(violationsOf(null)).containsExactly(amountRequired)
    }

    @Test
    fun aBlankAmountIsRequired() {
        assertThat(violationsOf("  ")).containsExactly(amountRequired)
    }

    @Test
    fun anAmountThatIsTextIsNotANumber() {
        assertThat(violationsOf("ten")).containsExactly(amountNotANumber)
    }

    @Test
    fun anAmountWithDecimalsIsNotANumberOfCents() {
        assertThat(violationsOf("10.5")).containsExactly(amountNotANumber)
    }

    @Test
    fun anAmountTooBigForANumberOfCentsIsNotANumber() {
        assertThat(violationsOf("99999999999999999999")).containsExactly(amountNotANumber)
    }
}
