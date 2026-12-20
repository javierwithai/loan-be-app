package com.javiermediavillavegas.loanapp.domain.model

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test of [MaxActiveLoans]. */
class MaxActiveLoansTest {

    @Test
    fun keepsTheCount() {
        assertThat(MaxActiveLoans(1).count).isEqualTo(1)
    }

    @Test
    fun rejectsACountOfZero() {
        assertThatThrownBy { MaxActiveLoans(0) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("The maximum number of active loans must be greater than 0")
    }

    @Test
    fun rejectsANegativeCount() {
        assertThatThrownBy { MaxActiveLoans(-1) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
