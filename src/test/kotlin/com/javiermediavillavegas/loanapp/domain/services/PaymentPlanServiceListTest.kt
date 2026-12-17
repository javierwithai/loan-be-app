package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.ListPaymentPlans
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlans
import com.javiermediavillavegas.loanapp.domain.validators.PaymentPlanFilterValidator
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of listing payment plans in [ListPaymentPlansService], with its dependencies mocked. */
class PaymentPlanServiceListTest {

    private val now = Instant.parse("2026-12-14T10:15:30Z")
    private val payIn4 = PaymentPlan(1, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE, now)
    private val months3 = PaymentPlan(2, "MONTHS_3", "3 months", 3, PlanFrequency.MONTHLY, 0, 10000, 200000, PlanStatus.ACTIVE, now)
    private val months6 = PaymentPlan(3, "MONTHS_6", "6 months", 6, PlanFrequency.MONTHLY, 1500, 20000, 500000, PlanStatus.ACTIVE, now)
    private val active = setOf(PlanStatus.ACTIVE)
    private val activeAndRetired = setOf(PlanStatus.ACTIVE, PlanStatus.RETIRED)

    private val findPaymentPlans = mock<FindPaymentPlans>()
    private val operatorAuthorization = mock<OperatorAuthorization>()
    private val paymentPlanFilterValidator = mock<PaymentPlanFilterValidator>()
    private val service = ListPaymentPlansService(findPaymentPlans, operatorAuthorization, paymentPlanFilterValidator)

    private fun repositoryHas(statuses: Set<PlanStatus>, vararg plans: PaymentPlan) {
        whenever(findPaymentPlans.find(FindPaymentPlans.Input(statuses))).thenReturn(FindPaymentPlans.Output(plans.toList()))
    }

    @Test
    fun asksOnlyForTheActivePlansByDefault() {
        repositoryHas(active, payIn4)

        service.list(ListPaymentPlans.Input(requestingUserId = null, includeRetired = false, amount = null))

        verify(findPaymentPlans).find(FindPaymentPlans.Input(active))
    }

    @Test
    fun asksForTheActiveAndTheRetiredPlansWhenIncludingRetired() {
        repositoryHas(activeAndRetired, payIn4)

        service.list(ListPaymentPlans.Input(requestingUserId = 1, includeRetired = true, amount = null))

        verify(findPaymentPlans).find(FindPaymentPlans.Input(activeAndRetired))
    }

    @Test
    fun answersThePlansInTheOrderOfTheRepository() {
        repositoryHas(active, months3, months6, payIn4)

        val output = service.list(ListPaymentPlans.Input(null, includeRetired = false, amount = null))

        assertThat(output.plans).containsExactly(months3, months6, payIn4)
    }

    @Test
    fun answersNoPlansWhenThereAreNone() {
        repositoryHas(active)

        val output = service.list(ListPaymentPlans.Input(null, includeRetired = false, amount = null))

        assertThat(output.plans).isEmpty()
    }

    @Test
    fun keepsOnlyThePlansThatAcceptTheAmountInTheirOrder() {
        repositoryHas(active, months3, months6, payIn4)

        val output = service.list(ListPaymentPlans.Input(null, includeRetired = false, amount = 150000))

        assertThat(output.plans).containsExactly(months3, months6)
    }

    @Test
    fun answersNoPlansWhenNoneAcceptsTheAmount() {
        repositoryHas(active, months3, months6, payIn4)

        val output = service.list(ListPaymentPlans.Input(null, includeRetired = false, amount = 4999))

        assertThat(output.plans).isEmpty()
    }

    @Test
    fun filtersByAmountAlsoTheRetiredPlans() {
        val retired = months3.copy(status = PlanStatus.RETIRED)
        repositoryHas(activeAndRetired, retired, payIn4)

        val output = service.list(ListPaymentPlans.Input(1, includeRetired = true, amount = 150000))

        assertThat(output.plans).containsExactly(retired)
    }

    @Test
    fun validatesTheAmount() {
        repositoryHas(active)

        service.list(ListPaymentPlans.Input(null, includeRetired = false, amount = 150000))

        verify(paymentPlanFilterValidator).validate(150000)
    }

    @Test
    fun doesNotAskForPlansWhenTheAmountIsNotValid() {
        val violations = listOf(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0)))
        whenever(paymentPlanFilterValidator.validate(0)).doThrow(ValidationFailedException(Subject.PAYMENT_PLAN, violations))

        assertThatThrownBy { service.list(ListPaymentPlans.Input(null, includeRetired = false, amount = 0)) }
            .isInstanceOf(ValidationFailedException::class.java)

        verifyNoInteractions(findPaymentPlans)
    }

    @Test
    fun needsNoOperatorForTheActivePlans() {
        repositoryHas(active, payIn4)

        service.list(ListPaymentPlans.Input(null, includeRetired = false, amount = null))

        verifyNoInteractions(operatorAuthorization)
    }

    @Test
    fun checksTheCallerIsAnOperatorBeforeValidatingTheAmountWhenIncludingRetired() {
        repositoryHas(activeAndRetired, payIn4)

        service.list(ListPaymentPlans.Input(1, includeRetired = true, amount = 150000))

        inOrder(operatorAuthorization, paymentPlanFilterValidator) {
            verify(operatorAuthorization).requireOperator(1)
            verify(paymentPlanFilterValidator).validate(150000)
        }
    }

    @Test
    fun doesNotValidateOrAskForPlansWhenIncludingRetiredAndTheCallerIsNotAnOperator() {
        whenever(operatorAuthorization.requireOperator(7)).doThrow(ForbiddenException())

        assertThatThrownBy { service.list(ListPaymentPlans.Input(7, includeRetired = true, amount = 150000)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(paymentPlanFilterValidator, findPaymentPlans)
    }
}
