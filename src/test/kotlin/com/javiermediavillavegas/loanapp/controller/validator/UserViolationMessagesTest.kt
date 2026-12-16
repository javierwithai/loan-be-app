package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the sentences a user reads for the problems of a user. */
class UserViolationMessagesTest {

    private fun messageOf(field: String, code: Code, params: Map<String, Any> = emptyMap()) =
        FieldViolation(Subject.USER, field, code, params).message

    @Test
    fun aMissingOrBlankFirstNameAsksForAName() {
        assertThat(messageOf("firstName", Code.REQUIRED)).isEqualTo("Enter a name.")
        assertThat(messageOf("firstName", Code.BLANK)).isEqualTo("Enter a name.")
    }

    @Test
    fun aTooLongFirstNameIsCalledTheName() {
        assertThat(messageOf("firstName", Code.TOO_LONG, mapOf("max" to 100)))
            .isEqualTo("The name can have at most 100 characters.")
    }

    @Test
    fun aFirstNameWithAnEmojiSaysSo() {
        assertThat(messageOf("firstName", Code.HAS_EMOJI)).isEqualTo("The name cannot contain emojis.")
    }

    @Test
    fun aMissingOrBlankLastNameAsksForALastName() {
        assertThat(messageOf("lastName", Code.REQUIRED)).isEqualTo("Enter a last name.")
        assertThat(messageOf("lastName", Code.BLANK)).isEqualTo("Enter a last name.")
    }

    @Test
    fun aTooLongLastNameSaysTheLimit() {
        assertThat(messageOf("lastName", Code.TOO_LONG, mapOf("max" to 100)))
            .isEqualTo("The last name can have at most 100 characters.")
    }

    @Test
    fun aLastNameWithAnEmojiSaysSo() {
        assertThat(messageOf("lastName", Code.HAS_EMOJI)).isEqualTo("The last name cannot contain emojis.")
    }

    @Test
    fun aMissingAgeAsksForIt() {
        assertThat(messageOf("age", Code.REQUIRED)).isEqualTo("Enter your age.")
    }

    @Test
    fun anAgeThatIsNotAWholeNumberSaysSo() {
        assertThat(messageOf("age", Code.INVALID)).isEqualTo("The age must be a whole number.")
    }

    @Test
    fun anAgeUnderTheMinimumSaysHowOldOneMustBe() {
        assertThat(messageOf("age", Code.AT_LEAST, mapOf("min" to 18)))
            .isEqualTo("You must be at least 18 years old.")
    }

    @Test
    fun anAgeOverTheMaximumAsksForAValidOne() {
        assertThat(messageOf("age", Code.AT_MOST, mapOf("max" to 120))).isEqualTo("Enter a valid age.")
    }

    @Test
    fun aMissingOrBlankEmailAsksForAnEmailAddress() {
        assertThat(messageOf("email", Code.REQUIRED)).isEqualTo("Enter an email address.")
        assertThat(messageOf("email", Code.BLANK)).isEqualTo("Enter an email address.")
    }

    @Test
    fun anEmailThatIsNotOneAsksForAValidOne() {
        val expected = "Enter a valid email address."

        assertThat(messageOf("email", Code.INVALID_FORMAT)).isEqualTo(expected)
        assertThat(messageOf("email", Code.TOO_LONG, mapOf("max" to 254))).isEqualTo(expected)
        assertThat(messageOf("email", Code.INVALID)).isEqualTo(expected)
    }

    @Test
    fun anEmailWithAnEmojiSaysSo() {
        assertThat(messageOf("email", Code.HAS_EMOJI)).isEqualTo("The email address cannot contain emojis.")
    }

    @Test
    fun aMissingOrUnreadableUserIdAsksToSignInAgain() {
        val expected = "We could not tell who you are. Please sign in again."

        assertThat(messageOf("id", Code.REQUIRED)).isEqualTo(expected)
        assertThat(messageOf("id", Code.INVALID)).isEqualTo(expected)
    }

    @Test
    fun theUserOfAPathIsCalledTheUser() {
        assertThat(messageOf("userId", Code.NOT_A_NUMBER)).isEqualTo("The user must be a number.")
    }
}
