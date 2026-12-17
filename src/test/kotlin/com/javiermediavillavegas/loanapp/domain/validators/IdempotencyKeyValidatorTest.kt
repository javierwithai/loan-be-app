package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [IdempotencyKeyValidator]: the rules about a request key. */
class IdempotencyKeyValidatorTest {

    private val validator = IdempotencyKeyValidator()

    @Test
    fun acceptsAKey() {
        assertThat(validator.violations("order-1")).isEmpty()
    }

    @Test
    fun acceptsAKeyOf64Characters() {
        assertThat(validator.violations("a".repeat(64))).isEmpty()
    }

    @Test
    fun aKeyOf65CharactersIsTooLong() {
        assertThat(validator.violations("a".repeat(65)))
            .containsExactly(DomainViolation("idempotencyKey", ViolationRule.TOO_LONG, mapOf("max" to 64)))
    }

    @Test
    fun anEmptyKeyIsRefused() {
        assertThat(validator.violations(""))
            .containsExactly(DomainViolation("idempotencyKey", ViolationRule.BLANK))
    }

    @Test
    fun aKeyOfSpacesIsBlankAndNotTooLong() {
        assertThat(validator.violations(" ".repeat(65)))
            .containsExactly(DomainViolation("idempotencyKey", ViolationRule.BLANK))
    }

    @Test
    fun theLengthIsCountedInCharactersAndNotInUtf16Units() {
        assertThat(validator.violations("😀".repeat(64))).isEmpty()
        assertThat(validator.violations("😀".repeat(65)))
            .containsExactly(DomainViolation("idempotencyKey", ViolationRule.TOO_LONG, mapOf("max" to 64)))
    }
}
