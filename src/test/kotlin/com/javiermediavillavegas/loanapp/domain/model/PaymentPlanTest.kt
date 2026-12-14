package com.javiermediavillavegas.loanapp.domain.model

import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [PaymentPlan]: retiring it and the amounts it accepts. */
class PaymentPlanTest {

    private val payIn4 = PaymentPlan(
        id = 1,
        code = "PAY_IN_4",
        name = "Pay in 4",
        installments = 4,
        frequency = PlanFrequency.BIWEEKLY,
        aprBasisPoints = 0,
        minAmount = 5000,
        maxAmount = 100000,
        status = PlanStatus.ACTIVE,
        createdAt = Instant.parse("2026-12-14T10:15:30Z"),
    )

    @Test
    fun retiringAnActivePlanMakesItRetired() {
        val retired = payIn4.retire()

        assertThat(retired.status).isEqualTo(PlanStatus.RETIRED)
    }

    @Test
    fun retiringKeepsEveryOtherValueOfThePlan() {
        val retired = payIn4.retire()

        assertThat(retired).isEqualTo(payIn4.copy(status = PlanStatus.RETIRED))
    }

    @Test
    fun retiringDoesNotChangeTheOriginalPlan() {
        payIn4.retire()

        assertThat(payIn4.status).isEqualTo(PlanStatus.ACTIVE)
    }

    @Test
    fun retiringARetiredPlanFailsWithItsId() {
        val retired = payIn4.copy(id = 7, status = PlanStatus.RETIRED)

        val exception = catchThrowableOfType(PaymentPlanAlreadyRetiredException::class.java) { retired.retire() }

        assertThat(exception.planId).isEqualTo(7)
    }

    @Test
    fun acceptsTheMinimumAmount() {
        assertThat(payIn4.accepts(5000)).isTrue()
    }

    @Test
    fun acceptsTheMaximumAmount() {
        assertThat(payIn4.accepts(100000)).isTrue()
    }

    @Test
    fun acceptsAnAmountBetweenTheLimits() {
        assertThat(payIn4.accepts(15000)).isTrue()
    }

    @Test
    fun rejectsAnAmountOneCentBelowTheMinimum() {
        assertThat(payIn4.accepts(4999)).isFalse()
    }

    @Test
    fun rejectsAnAmountOneCentAboveTheMaximum() {
        assertThat(payIn4.accepts(100001)).isFalse()
    }

    @Test
    fun aRetiredPlanStillAcceptsTheAmountsWithinItsLimits() {
        val retired = payIn4.copy(status = PlanStatus.RETIRED)

        assertThat(retired.accepts(15000)).isTrue()
    }
}
