package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [PaymentPlanValidator]: every rule, at its limits, and several problems at once. */
class PaymentPlanValidatorTest {

    private val validator = PaymentPlanValidator()

    private val codeMessage = "Only capital letters, digits and _, starting with a letter."

    private fun validate(
        code: String = "PAY_IN_4",
        name: String = "Pay in 4",
        installments: Int = 4,
        aprBasisPoints: Int = 0,
        minAmount: Long = 5000,
        maxAmount: Long = 100000,
    ) = validator.validate(
        PaymentPlanValues(code, name, installments, PlanFrequency.BIWEEKLY, aprBasisPoints, minAmount, maxAmount)
    )

    /** The violations reported for the plan, or none if it is valid. */
    private fun violationsOf(validation: () -> Unit): List<DomainViolation> {
        val exception = catchThrowableOfType(ValidationFailedException::class.java) { validation() }
        return exception.violations
    }

    @Test
    fun acceptsAValidPlan() {
        assertThatCode { validate() }.doesNotThrowAnyException()
    }

    // code

    @Test
    fun acceptsACodeOfASingleLetter() {
        assertThatCode { validate(code = "A") }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsACodeOf40Characters() {
        assertThatCode { validate(code = "A".repeat(40)) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsACodeOf41Characters() {
        assertThat(violationsOf { validate(code = "A".repeat(41)) })
            .containsExactly(DomainViolation("code", "Must have at most 40 characters."))
    }

    @Test
    fun rejectsAnEmptyCode() {
        assertThat(violationsOf { validate(code = "") })
            .containsExactly(DomainViolation("code", codeMessage))
    }

    @Test
    fun rejectsACodeWithLowercaseLettersAndSpaces() {
        assertThat(violationsOf { validate(code = "pay in 4") })
            .containsExactly(DomainViolation("code", codeMessage))
    }

    @Test
    fun rejectsACodeThatStartsWithADigit() {
        assertThat(violationsOf { validate(code = "4_PAYMENTS") })
            .containsExactly(DomainViolation("code", codeMessage))
    }

    @Test
    fun rejectsACodeThatStartsWithAnUnderscore() {
        assertThat(violationsOf { validate(code = "_PAY") })
            .containsExactly(DomainViolation("code", codeMessage))
    }

    @Test
    fun reportsOnlyTheFormatOfACodeThatIsTooLongAndHasBadCharacters() {
        assertThat(violationsOf { validate(code = "a".repeat(41)) })
            .containsExactly(DomainViolation("code", codeMessage))
    }

    // name

    @Test
    fun acceptsANameOf100Characters() {
        assertThatCode { validate(name = "n".repeat(100)) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsANameOf101Characters() {
        assertThat(violationsOf { validate(name = "n".repeat(101)) })
            .containsExactly(DomainViolation("name", "Must have at most 100 characters."))
    }

    @Test
    fun rejectsAnEmptyName() {
        assertThat(violationsOf { validate(name = "") })
            .containsExactly(DomainViolation("name", "Must not be blank."))
    }

    @Test
    fun rejectsANameOfOnlySpaces() {
        assertThat(violationsOf { validate(name = "   ") })
            .containsExactly(DomainViolation("name", "Must not be blank."))
    }

    // installments

    @Test
    fun acceptsASingleInstallment() {
        assertThatCode { validate(installments = 1) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsSixtyInstallments() {
        assertThatCode { validate(installments = 60) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsZeroInstallments() {
        assertThat(violationsOf { validate(installments = 0) })
            .containsExactly(DomainViolation("installments", "Must be between 1 and 60."))
    }

    @Test
    fun rejectsSixtyOneInstallments() {
        assertThat(violationsOf { validate(installments = 61) })
            .containsExactly(DomainViolation("installments", "Must be between 1 and 60."))
    }

    @Test
    fun rejectsNegativeInstallments() {
        assertThat(violationsOf { validate(installments = -4) })
            .containsExactly(DomainViolation("installments", "Must be between 1 and 60."))
    }

    // aprBasisPoints

    @Test
    fun acceptsARateOfZero() {
        assertThatCode { validate(aprBasisPoints = 0) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsTheMaximumRateOf3600() {
        assertThatCode { validate(aprBasisPoints = 3600) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsANegativeRate() {
        assertThat(violationsOf { validate(aprBasisPoints = -1) })
            .containsExactly(DomainViolation("aprBasisPoints", "Must be between 0 and 3600."))
    }

    @Test
    fun rejectsARateAbove3600() {
        assertThat(violationsOf { validate(aprBasisPoints = 3601) })
            .containsExactly(DomainViolation("aprBasisPoints", "Must be between 0 and 3600."))
    }

    // minAmount and maxAmount

    @Test
    fun acceptsAMinimumAmountOfOneCent() {
        assertThatCode { validate(minAmount = 1, maxAmount = 2) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsAMinimumAmountOfZero() {
        assertThat(violationsOf { validate(minAmount = 0) })
            .containsExactly(DomainViolation("minAmount", "Must be greater than 0."))
    }

    @Test
    fun rejectsANegativeMinimumAmount() {
        assertThat(violationsOf { validate(minAmount = -5000) })
            .containsExactly(DomainViolation("minAmount", "Must be greater than 0."))
    }

    @Test
    fun acceptsAMaximumAmountOneCentAboveTheMinimum() {
        assertThatCode { validate(minAmount = 5000, maxAmount = 5001) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsAMaximumAmountEqualToTheMinimum() {
        assertThat(violationsOf { validate(minAmount = 5000, maxAmount = 5000) })
            .containsExactly(DomainViolation("maxAmount", "Must be greater than minAmount."))
    }

    @Test
    fun rejectsAMaximumAmountBelowTheMinimum() {
        assertThat(violationsOf { validate(minAmount = 5000, maxAmount = 4999) })
            .containsExactly(DomainViolation("maxAmount", "Must be greater than minAmount."))
    }

    @Test
    fun doesNotCompareTheMaximumWithAnInvalidMinimum() {
        assertThat(violationsOf { validate(minAmount = 0, maxAmount = 0) })
            .containsExactly(DomainViolation("minAmount", "Must be greater than 0."))
    }

    // several problems

    @Test
    fun reportsEveryProblemAtOnceInTheOrderOfTheFields() {
        val violations = violationsOf {
            validate(
                code = "pay in 4",
                name = "  ",
                installments = 0,
                aprBasisPoints = 4000,
                minAmount = 5000,
                maxAmount = 5000,
            )
        }

        assertThat(violations).containsExactly(
            DomainViolation("code", codeMessage),
            DomainViolation("name", "Must not be blank."),
            DomainViolation("installments", "Must be between 1 and 60."),
            DomainViolation("aprBasisPoints", "Must be between 0 and 3600."),
            DomainViolation("maxAmount", "Must be greater than minAmount."),
        )
    }
}
