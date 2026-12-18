package com.javiermediavillavegas.loanapp.domain.exception

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the exceptions about request keys. */
class IdempotencyExceptionsTest {

    @Test
    fun anOperationThatWasAlreadyPerformedSaysSo() {
        assertThat(OperationAlreadyPerformedException()).hasMessage("The operation has already been performed.")
    }
}
