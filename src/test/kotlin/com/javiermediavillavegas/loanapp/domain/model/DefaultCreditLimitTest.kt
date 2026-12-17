package com.javiermediavillavegas.loanapp.domain.model

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test of [DefaultCreditLimit]. */
class DefaultCreditLimitTest {

    @Test
    fun keepsTheAmountInCents() {
        assertThat(DefaultCreditLimit(1).cents).isEqualTo(1)
    }

    @Test
    fun rejectsALimitOfZero() {
        assertThatThrownBy { DefaultCreditLimit(0) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("The default credit limit must be greater than 0")
    }

    @Test
    fun rejectsANegativeLimit() {
        assertThatThrownBy { DefaultCreditLimit(-1) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
