package com.javiermediavillavegas.loanapp.controller

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the status that the codes about loans are answered with. */
class ProblemCodeLoanTest {

    @Test
    fun aLoanThatDoesNotExistIsNotFound() {
        assertThat(ProblemCode.LOAN_NOT_FOUND.status.value()).isEqualTo(404)
    }
}
