package com.javiermediavillavegas.loanapp.domain.exception

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the exceptions about loans. */
class LoanExceptionsTest {

    @Test
    fun aLoanThatDoesNotExistIsNamedByItsId() {
        val exception = LoanNotFoundException(99)

        assertThat(exception.loanId).isEqualTo(99)
        assertThat(exception).hasMessage("Loan 99 does not exist.")
    }
}
