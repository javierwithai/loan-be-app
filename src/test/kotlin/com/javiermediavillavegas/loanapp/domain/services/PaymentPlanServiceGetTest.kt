package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.GetPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.SavePaymentPlan
import com.javiermediavillavegas.loanapp.domain.validators.PaymentPlanValidator
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of reading a payment plan in [PaymentPlanService], with its dependencies mocked. */
class PaymentPlanServiceGetTest {

    private val now = Instant.parse("2026-12-14T10:15:30Z")
    private val plan = PaymentPlan(1, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE, now)

    private val findPaymentPlan = mock<FindPaymentPlan>()
    private val operatorAuthorization = mock<OperatorAuthorization>()
    private val service = PaymentPlanService(
        mock<SavePaymentPlan>(),
        findPaymentPlan,
        operatorAuthorization,
        mock<PaymentPlanValidator>(),
        Clock.fixed(now, ZoneOffset.UTC),
    )

    @Test
    fun answersThePlanWithThatId() {
        whenever(findPaymentPlan.find(FindPaymentPlan.Input(1))).thenReturn(FindPaymentPlan.Output(plan))

        val output = service.get(GetPaymentPlan.Input(1))

        assertThat(output.plan).isEqualTo(plan)
    }

    @Test
    fun asksForThePlanWithThatId() {
        whenever(findPaymentPlan.find(FindPaymentPlan.Input(1))).thenReturn(FindPaymentPlan.Output(plan))

        service.get(GetPaymentPlan.Input(1))

        verify(findPaymentPlan).find(FindPaymentPlan.Input(1))
    }

    @Test
    fun answersARetiredPlanToo() {
        val retired = plan.copy(status = PlanStatus.RETIRED)
        whenever(findPaymentPlan.find(FindPaymentPlan.Input(1))).thenReturn(FindPaymentPlan.Output(retired))

        val output = service.get(GetPaymentPlan.Input(1))

        assertThat(output.plan.status).isEqualTo(PlanStatus.RETIRED)
    }

    @Test
    fun failsWithTheIdWhenThereIsNoPlanWithIt() {
        whenever(findPaymentPlan.find(FindPaymentPlan.Input(99))).thenReturn(FindPaymentPlan.Output(null))

        val exception = catchThrowableOfType(PaymentPlanNotFoundException::class.java) {
            service.get(GetPaymentPlan.Input(99))
        }

        assertThat(exception.planId).isEqualTo(99)
    }

    @Test
    fun needsNoOperator() {
        whenever(findPaymentPlan.find(FindPaymentPlan.Input(1))).thenReturn(FindPaymentPlan.Output(plan))

        service.get(GetPaymentPlan.Input(1))

        verifyNoInteractions(operatorAuthorization)
    }
}
