package com.javiermediavillavegas.loanapp.domain.exception

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the exceptions about merchants. */
class MerchantExceptionsTest {

    @Test
    fun aMerchantThatDoesNotExistIsNamedByItsId() {
        val exception = MerchantNotFoundException(99)

        assertThat(exception.merchantId).isEqualTo(99)
        assertThat(exception).hasMessage("Merchant 99 does not exist.")
    }
}
