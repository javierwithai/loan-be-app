package com.javiermediavillavegas.loanapp.controller

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the status that the codes about merchants are answered with. */
class ProblemCodeMerchantTest {

    @Test
    fun aMerchantThatDoesNotExistIsNotFound() {
        assertThat(ProblemCode.MERCHANT_NOT_FOUND.status.value()).isEqualTo(404)
    }
}
