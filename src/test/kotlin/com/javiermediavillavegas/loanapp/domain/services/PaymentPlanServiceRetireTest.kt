package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.RetirePaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.MarkPaymentPlanRetired
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of retiring a payment plan in [RetirePaymentPlanService], with its dependencies mocked. */
class PaymentPlanServiceRetireTest {

    private val now = Instant.parse("2026-12-14T10:15:30Z")
    private val plan = PaymentPlan(1, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE, now)

    private val findPaymentPlan = mock<FindPaymentPlan>()
    private val markPaymentPlanRetired = mock<MarkPaymentPlanRetired>()
    private val operatorAuthorization = mock<OperatorAuthorization>()
    private val service = RetirePaymentPlanService(findPaymentPlan, markPaymentPlanRetired, operatorAuthorization)

    private val input = RetirePaymentPlan.Input(requestingOperatorId = 1, planId = 1)

    private fun planIsStored(stored: PaymentPlan?) {
        whenever(findPaymentPlan.find(FindPaymentPlan.Input(stored?.id ?: 99))).thenReturn(FindPaymentPlan.Output(stored))
    }

    @Test
    fun checksTheCallerIsAnOperatorThenFindsThePlanThenMarksItRetired() {
        planIsStored(plan)
        whenever(markPaymentPlanRetired.markRetired(MarkPaymentPlanRetired.Input(1)))
            .thenReturn(MarkPaymentPlanRetired.Output(true))

        service.retire(input)

        inOrder(operatorAuthorization, findPaymentPlan, markPaymentPlanRetired) {
            verify(operatorAuthorization).requireOperator(1)
            verify(findPaymentPlan).find(FindPaymentPlan.Input(1))
            verify(markPaymentPlanRetired).markRetired(MarkPaymentPlanRetired.Input(1))
        }
    }

    @Test
    fun answersThePlanRetiredWithTheRestOfItsValuesUnchanged() {
        planIsStored(plan)
        whenever(markPaymentPlanRetired.markRetired(MarkPaymentPlanRetired.Input(1)))
            .thenReturn(MarkPaymentPlanRetired.Output(true))

        val output = service.retire(input)

        assertThat(output.plan).isEqualTo(plan.copy(status = PlanStatus.RETIRED))
    }

    @Test
    fun doesNotFindOrMarkAnythingWhenTheCallerIsNotAnOperator() {
        whenever(operatorAuthorization.requireOperator(7)).doThrow(ForbiddenException())

        assertThatThrownBy { service.retire(RetirePaymentPlan.Input(7, 1)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(findPaymentPlan, markPaymentPlanRetired)
    }

    @Test
    fun failsWithTheIdWhenThereIsNoPlanWithItAndMarksNothing() {
        planIsStored(null)

        val exception = catchThrowableOfType(PaymentPlanNotFoundException::class.java) {
            service.retire(RetirePaymentPlan.Input(1, 99))
        }

        assertThat(exception.planId).isEqualTo(99)
        verifyNoInteractions(markPaymentPlanRetired)
    }

    @Test
    fun failsWithTheIdWhenThePlanIsAlreadyRetiredAndMarksNothing() {
        planIsStored(plan.copy(status = PlanStatus.RETIRED))

        val exception = catchThrowableOfType(PaymentPlanAlreadyRetiredException::class.java) { service.retire(input) }

        assertThat(exception.planId).isEqualTo(1)
        verifyNoInteractions(markPaymentPlanRetired)
    }

    @Test
    fun failsWhenAnotherRequestRetiredThePlanInBetween() {
        planIsStored(plan)
        whenever(markPaymentPlanRetired.markRetired(MarkPaymentPlanRetired.Input(1)))
            .thenReturn(MarkPaymentPlanRetired.Output(false))

        val exception = catchThrowableOfType(PaymentPlanAlreadyRetiredException::class.java) { service.retire(input) }

        assertThat(exception.planId).isEqualTo(1)
    }
}
