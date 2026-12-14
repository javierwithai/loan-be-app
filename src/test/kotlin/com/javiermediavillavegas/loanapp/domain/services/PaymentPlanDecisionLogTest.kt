package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.CreatePaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.inports.RetirePaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.MarkPaymentPlanRetired
import com.javiermediavillavegas.loanapp.domain.services.outports.SavePaymentPlan
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of the lines written for the changes the business makes. */
@Isolated
class PaymentPlanDecisionLogTest {

    private val now = Instant.parse("2026-12-14T10:15:30Z")
    private val values = PaymentPlanValues("PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000)
    private val plan =
        PaymentPlan(3, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE, now)

    private val savePaymentPlan = mock<SavePaymentPlan>()
    private val createService =
        CreatePaymentPlanService(savePaymentPlan, mock(), mock(), Clock.fixed(now, ZoneOffset.UTC))

    private val findPaymentPlan = mock<FindPaymentPlan>()
    private val markPaymentPlanRetired = mock<MarkPaymentPlanRetired>()
    private val retireService = RetirePaymentPlanService(findPaymentPlan, markPaymentPlanRetired, mock())

    @Test
    fun saysWhichPlanWasCreatedAndByWhom() {
        whenever(savePaymentPlan.save(SavePaymentPlan.Input(values, now))).thenReturn(SavePaymentPlan.Output(plan))

        LogCapture(CreatePaymentPlanService::class.java).use { log ->
            createService.create(CreatePaymentPlan.Input(1, values))

            assertThat(log.lines()).containsExactly("INFO Payment plan 3 (PAY_IN_4) created by user 1")
        }
    }

    @Test
    fun saysWhichPlanWasRetiredAndByWhom() {
        whenever(findPaymentPlan.find(FindPaymentPlan.Input(3))).thenReturn(FindPaymentPlan.Output(plan))
        whenever(markPaymentPlanRetired.markRetired(MarkPaymentPlanRetired.Input(3)))
            .thenReturn(MarkPaymentPlanRetired.Output(true))

        LogCapture(RetirePaymentPlanService::class.java).use { log ->
            retireService.retire(RetirePaymentPlan.Input(1, 3))

            assertThat(log.lines()).containsExactly("INFO Payment plan 3 (PAY_IN_4) retired by user 1")
        }
    }

    @Test
    fun doesNotSayAPlanWasCreatedWhenSavingItFails() {
        whenever(savePaymentPlan.save(SavePaymentPlan.Input(values, now))).doThrow(ForbiddenException())

        LogCapture(CreatePaymentPlanService::class.java).use { log ->
            assertThatThrownBy { createService.create(CreatePaymentPlan.Input(1, values)) }
                .isInstanceOf(ForbiddenException::class.java)

            assertThat(log.lines()).isEmpty()
        }
    }
}
