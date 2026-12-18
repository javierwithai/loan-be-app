package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [MerchantValidator]: the rules about the values of a merchant. */
class MerchantValidatorTest {

    private val validator = MerchantValidator()

    private fun violationsOf(values: MerchantValues): List<DomainViolation> {
        val exception = catchThrowableOfType(ValidationFailedException::class.java) { validator.validate(values) }
        return exception.violations
    }

    @Test
    fun acceptsAValidName() {
        assertThatCode { validator.validate(MerchantValues("Book Store")) }.doesNotThrowAnyException()
    }

    @Test
    fun aBlankNameIsRefused() {
        assertThat(violationsOf(MerchantValues("  ")))
            .containsExactly(DomainViolation("name", ViolationRule.BLANK))
    }

    @Test
    fun acceptsANameOf100Characters() {
        assertThatCode { validator.validate(MerchantValues("a".repeat(100))) }.doesNotThrowAnyException()
    }

    @Test
    fun aNameOf101CharactersIsTooLong() {
        assertThat(violationsOf(MerchantValues("a".repeat(101))))
            .containsExactly(DomainViolation("name", ViolationRule.TOO_LONG, mapOf("max" to 100)))
    }

    @Test
    fun aNameWithAnEmojiIsRefused() {
        assertThat(violationsOf(MerchantValues("Books 📚")))
            .containsExactly(DomainViolation("name", ViolationRule.HAS_EMOJI))
    }

    @Test
    fun aProblemIsAboutAMerchant() {
        val exception = catchThrowableOfType(ValidationFailedException::class.java) {
            validator.validate(MerchantValues(""))
        }

        assertThat(exception.subject).isEqualTo(Subject.MERCHANT)
    }

    @Test
    fun theViolationsOfAValidNameAreEmpty() {
        assertThat(validator.violations(MerchantValues("Book Store"))).isEmpty()
    }

    @Test
    fun theViolationsOfABlankNameAreReturnedWithoutThrowing() {
        assertThat(validator.violations(MerchantValues("  ")))
            .containsExactly(DomainViolation("name", ViolationRule.BLANK))
    }

    @Test
    fun theViolationsOfANameWithAnEmojiAreReturnedWithoutThrowing() {
        assertThat(validator.violations(MerchantValues("Books 📚")))
            .containsExactly(DomainViolation("name", ViolationRule.HAS_EMOJI))
    }
}
