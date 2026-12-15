package com.javiermediavillavegas.loanapp.controller

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the status that the codes of the loan quote are answered with. */
class ProblemCodeQuoteTest {

    @Test
    fun aRetiredPlanIsUnprocessable() {
        assertThat(ProblemCode.PLAN_RETIRED.status.value()).isEqualTo(422)
    }

    @Test
    fun anAmountNotAllowedForThePlanIsUnprocessable() {
        assertThat(ProblemCode.AMOUNT_NOT_ALLOWED_FOR_PLAN.status.value()).isEqualTo(422)
    }

    @Test
    fun anAmountTooSmallForThePlanIsUnprocessable() {
        assertThat(ProblemCode.AMOUNT_TOO_SMALL_FOR_PLAN.status.value()).isEqualTo(422)
    }
}
