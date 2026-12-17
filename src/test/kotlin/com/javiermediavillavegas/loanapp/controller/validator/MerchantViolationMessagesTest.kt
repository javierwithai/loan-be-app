package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the sentences a user reads for the problems of a merchant. */
class MerchantViolationMessagesTest {

    private fun messageOf(field: String, code: Code, params: Map<String, Any> = emptyMap()) =
        FieldViolation(Subject.MERCHANT, field, code, params).message

    @Test
    fun aMissingOrBlankMerchantNameAsksForAName() {
        assertThat(messageOf("name", Code.REQUIRED)).isEqualTo("Enter a name.")
        assertThat(messageOf("name", Code.BLANK)).isEqualTo("Enter a name.")
    }

    @Test
    fun aTooLongMerchantNameSaysTheLimit() {
        assertThat(messageOf("name", Code.TOO_LONG, mapOf("max" to 100)))
            .isEqualTo("The name can have at most 100 characters.")
    }

    @Test
    fun aMerchantNameWithAnEmojiSaysSo() {
        assertThat(messageOf("name", Code.HAS_EMOJI)).isEqualTo("The name cannot contain emojis.")
    }

    @Test
    fun theMerchantOfAPathIsCalledTheMerchant() {
        assertThat(messageOf("merchantId", Code.NOT_A_NUMBER)).isEqualTo("The merchant must be a number.")
    }
}
