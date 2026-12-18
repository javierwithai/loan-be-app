package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the sentences about the request key (the header `Idempotency-Key`). */
class IdempotencyKeyViolationMessagesTest {

    private fun messageOf(code: FieldViolation.Code, subject: Subject = Subject.MERCHANT, params: Map<String, Any> = emptyMap()) =
        FieldViolation(subject, "Idempotency-Key", code, params).message

    @Test
    fun aMissingKeyAsksForOne() {
        assertThat(messageOf(FieldViolation.Code.REQUIRED)).isEqualTo("Send a request key.")
    }

    @Test
    fun aBlankKeyAsksForOne() {
        assertThat(messageOf(FieldViolation.Code.BLANK)).isEqualTo("Send a request key.")
    }

    @Test
    fun aKeyThatIsTooLongSaysTheLimit() {
        assertThat(messageOf(FieldViolation.Code.TOO_LONG, params = mapOf("max" to 64)))
            .isEqualTo("The request key can have at most 64 characters.")
    }

    @Test
    fun theSentencesDoNotDependOnWhatTheOperationIsAbout() {
        Subject.entries.forEach { subject ->
            assertThat(messageOf(FieldViolation.Code.REQUIRED, subject)).isEqualTo("Send a request key.")
        }
    }
}
