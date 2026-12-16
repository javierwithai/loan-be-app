package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.CreatePaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.SavePaymentPlan
import com.javiermediavillavegas.loanapp.domain.validators.PaymentPlanValidator
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of creating a payment plan in [CreatePaymentPlanService], with its dependencies mocked. */
class PaymentPlanServiceCreateTest {

    private val now = Instant.parse("2026-12-14T10:15:30Z")
    private val values = PaymentPlanValues("PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000)
    private val savedPlan = PaymentPlan(1, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE, now)

    private val savePaymentPlan = mock<SavePaymentPlan>()
    private val operatorAuthorization = mock<OperatorAuthorization>()
    private val paymentPlanValidator = mock<PaymentPlanValidator>()
    private val service = CreatePaymentPlanService(
        savePaymentPlan,
        operatorAuthorization,
        paymentPlanValidator,
        Clock.fixed(now, ZoneOffset.UTC),
    )

    private val input = CreatePaymentPlan.Input(requestingUserId = 1, values = values)

    @Test
    fun checksTheCallerIsAnOperatorThenValidatesThenSaves() {
        whenever(savePaymentPlan.save(SavePaymentPlan.Input(values, now))).thenReturn(SavePaymentPlan.Output(savedPlan))

        service.create(input)

        inOrder(operatorAuthorization, paymentPlanValidator, savePaymentPlan) {
            verify(operatorAuthorization).requireOperator(1)
            verify(paymentPlanValidator).validate(values)
            verify(savePaymentPlan).save(SavePaymentPlan.Input(values, now))
        }
    }

    @Test
    fun answersThePlanThatWasSaved() {
        whenever(savePaymentPlan.save(SavePaymentPlan.Input(values, now))).thenReturn(SavePaymentPlan.Output(savedPlan))

        val output = service.create(input)

        assertThat(output.plan).isEqualTo(savedPlan)
    }

    @Test
    fun doesNotValidateOrSaveWhenTheCallerIsNotAnOperator() {
        whenever(operatorAuthorization.requireOperator(7)).doThrow(ForbiddenException())

        assertThatThrownBy { service.create(CreatePaymentPlan.Input(7, values)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(paymentPlanValidator, savePaymentPlan)
    }

    @Test
    fun doesNotSaveWhenTheValuesAreNotValid() {
        val violations = listOf(DomainViolation("installments", ViolationRule.OUT_OF_RANGE, mapOf("min" to 1, "max" to 60)))
        whenever(paymentPlanValidator.validate(values)).doThrow(ValidationFailedException(Subject.PAYMENT_PLAN, violations))

        assertThatThrownBy { service.create(input) }.isInstanceOf(ValidationFailedException::class.java)

        verifyNoInteractions(savePaymentPlan)
    }

    @Test
    fun letsATakenCodeFailTheCreation() {
        whenever(savePaymentPlan.save(SavePaymentPlan.Input(values, now)))
            .doThrow(PaymentPlanCodeAlreadyExistsException("PAY_IN_4"))

        assertThatThrownBy { service.create(input) }.isInstanceOf(PaymentPlanCodeAlreadyExistsException::class.java)
    }
}
