package com.javiermediavillavegas.loanapp.controller

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the status that the codes about credit are answered with. */
class ProblemCodeCreditTest {

    @Test
    fun aLoanTheCreditDecisionDeclinesIsUnprocessable() {
        assertThat(ProblemCode.CREDIT_DECLINED.status.value()).isEqualTo(422)
    }
}
