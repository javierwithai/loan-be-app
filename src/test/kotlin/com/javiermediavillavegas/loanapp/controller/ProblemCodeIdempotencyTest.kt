package com.javiermediavillavegas.loanapp.controller

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the status that the codes about request keys are answered with. */
class ProblemCodeIdempotencyTest {

    @Test
    fun anOperationThatWasAlreadyPerformedIsAConflict() {
        assertThat(ProblemCode.OPERATION_ALREADY_PERFORMED.status.value()).isEqualTo(409)
    }
}
