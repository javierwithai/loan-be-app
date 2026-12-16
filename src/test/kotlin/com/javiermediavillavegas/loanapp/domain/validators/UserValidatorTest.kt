package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.UserValues
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [UserValidator]: the rules about the values of a user. */
class UserValidatorTest {

    private val validator = UserValidator()

    private val ana = UserValues("Ana", "García", 30, "ana@example.com")

    private fun violationsOf(values: UserValues): List<DomainViolation> {
        val exception = catchThrowableOfType(ValidationFailedException::class.java) { validator.validate(values) }
        return exception.violations
    }

    @Test
    fun acceptsAValidUser() {
        assertThatCode { validator.validate(ana) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsNamesWithAccentsOtherAlphabetsDigitsAndTextEmoticons() {
        assertThatCode { validator.validate(ana.copy(firstName = "José María #2 :)", lastName = "Ødegård-Иванов 李")) }.doesNotThrowAnyException()
    }

    @Test
    fun aProblemIsAboutAUser() {
        val exception = catchThrowableOfType(ValidationFailedException::class.java) {
            validator.validate(ana.copy(age = 17))
        }

        assertThat(exception.subject).isEqualTo(Subject.USER)
    }

    @Test
    fun aBlankFirstNameIsRefused() {
        assertThat(violationsOf(ana.copy(firstName = "   ")))
            .containsExactly(DomainViolation("firstName", ViolationRule.BLANK))
    }

    @Test
    fun acceptsFirstNameOf100Characters() {
        assertThatCode { validator.validate(ana.copy(firstName = "a".repeat(100))) }.doesNotThrowAnyException()
    }

    @Test
    fun aFirstNameOf101CharactersIsTooLong() {
        assertThat(violationsOf(ana.copy(firstName = "a".repeat(101))))
            .containsExactly(DomainViolation("firstName", ViolationRule.TOO_LONG, mapOf("max" to 100)))
    }

    @Test
    fun aFirstNameWithAnEmojiIsRefused() {
        assertThat(violationsOf(ana.copy(firstName = "Ana 😀")))
            .containsExactly(DomainViolation("firstName", ViolationRule.HAS_EMOJI))
    }

    @Test
    fun aBlankLastNameIsRefused() {
        assertThat(violationsOf(ana.copy(lastName = "   ")))
            .containsExactly(DomainViolation("lastName", ViolationRule.BLANK))
    }

    @Test
    fun acceptsLastNameOf100Characters() {
        assertThatCode { validator.validate(ana.copy(lastName = "a".repeat(100))) }.doesNotThrowAnyException()
    }

    @Test
    fun aLastNameOf101CharactersIsTooLong() {
        assertThat(violationsOf(ana.copy(lastName = "a".repeat(101))))
            .containsExactly(DomainViolation("lastName", ViolationRule.TOO_LONG, mapOf("max" to 100)))
    }

    @Test
    fun aLastNameWithAnEmojiIsRefused() {
        assertThat(violationsOf(ana.copy(lastName = "Ana 😀")))
            .containsExactly(DomainViolation("lastName", ViolationRule.HAS_EMOJI))
    }

    @Test
    fun aFlagIsAnEmojiToo() {
        assertThat(violationsOf(ana.copy(firstName = "Ana 🇦🇷")))
            .containsExactly(DomainViolation("firstName", ViolationRule.HAS_EMOJI))
    }

    @Test
    fun aKeycapIsAnEmojiToo() {
        assertThat(violationsOf(ana.copy(firstName = "Ana 1️⃣")))
            .containsExactly(DomainViolation("firstName", ViolationRule.HAS_EMOJI))
    }

    @Test
    fun aSymbolThatCanBeShownAsAnEmojiIsRefused() {
        assertThat(violationsOf(ana.copy(lastName = "García ©")))
            .containsExactly(DomainViolation("lastName", ViolationRule.HAS_EMOJI))
    }

    @Test
    fun anAgeOf17IsUnderTheMinimum() {
        assertThat(violationsOf(ana.copy(age = 17)))
            .containsExactly(DomainViolation("age", ViolationRule.AT_LEAST, mapOf("min" to 18)))
    }

    @Test
    fun accepts18YearsOld() {
        assertThatCode { validator.validate(ana.copy(age = 18)) }.doesNotThrowAnyException()
    }

    @Test
    fun accepts120YearsOld() {
        assertThatCode { validator.validate(ana.copy(age = 120)) }.doesNotThrowAnyException()
    }

    @Test
    fun anAgeOf121IsOverTheMaximum() {
        assertThat(violationsOf(ana.copy(age = 121)))
            .containsExactly(DomainViolation("age", ViolationRule.AT_MOST, mapOf("max" to 120)))
    }

    @Test
    fun aBlankEmailIsRefused() {
        assertThat(violationsOf(ana.copy(email = " ")))
            .containsExactly(DomainViolation("email", ViolationRule.BLANK))
    }

    @Test
    fun anEmailWithoutAnAtIsRefused() {
        assertThat(violationsOf(ana.copy(email = "ana.example.com")))
            .containsExactly(DomainViolation("email", ViolationRule.INVALID_FORMAT))
    }

    @Test
    fun anEmailWithTwoAtsIsRefused() {
        assertThat(violationsOf(ana.copy(email = "ana@@example.com")))
            .containsExactly(DomainViolation("email", ViolationRule.INVALID_FORMAT))
    }

    @Test
    fun anEmailWithoutADotAfterTheAtIsRefused() {
        assertThat(violationsOf(ana.copy(email = "ana@example")))
            .containsExactly(DomainViolation("email", ViolationRule.INVALID_FORMAT))
    }

    @Test
    fun anEmailWithNothingBeforeTheAtIsRefused() {
        assertThat(violationsOf(ana.copy(email = "@example.com")))
            .containsExactly(DomainViolation("email", ViolationRule.INVALID_FORMAT))
    }

    @Test
    fun anEmailWithASpaceIsRefused() {
        assertThat(violationsOf(ana.copy(email = "ana @example.com")))
            .containsExactly(DomainViolation("email", ViolationRule.INVALID_FORMAT))
    }

    @Test
    fun acceptsAnEmailOf254Characters() {
        assertThatCode { validator.validate(ana.copy(email = "a".repeat(242) + "@example.com")) }.doesNotThrowAnyException()
    }

    @Test
    fun anEmailOf255CharactersIsRefused() {
        assertThat(violationsOf(ana.copy(email = "a".repeat(243) + "@example.com")))
            .containsExactly(DomainViolation("email", ViolationRule.INVALID_FORMAT))
    }

    @Test
    fun anEmailWithAnEmojiIsRefusedForTheEmoji() {
        assertThat(violationsOf(ana.copy(email = "ana😀@example.com")))
            .containsExactly(DomainViolation("email", ViolationRule.HAS_EMOJI))
    }

    @Test
    fun reportsEveryProblemAtOnceInTheOrderOfTheFields() {
        assertThat(violationsOf(UserValues("", "a".repeat(101), 16, "ana"))).containsExactly(
            DomainViolation("firstName", ViolationRule.BLANK),
            DomainViolation("lastName", ViolationRule.TOO_LONG, mapOf("max" to 100)),
            DomainViolation("age", ViolationRule.AT_LEAST, mapOf("min" to 18)),
            DomainViolation("email", ViolationRule.INVALID_FORMAT),
        )
    }
}
