package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.services.inports.CreatePaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.SavePaymentPlan
import com.javiermediavillavegas.loanapp.domain.validators.PaymentPlanValidator
import java.time.Clock
import java.time.Instant
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** The use cases of payment plans. */
@Service
@Transactional
class PaymentPlanService(
    private val savePaymentPlan: SavePaymentPlan,
    private val operatorAuthorization: OperatorAuthorization,
    private val paymentPlanValidator: PaymentPlanValidator,
    private val clock: Clock,
) : CreatePaymentPlan {

    override fun create(input: CreatePaymentPlan.Input): CreatePaymentPlan.Output {
        operatorAuthorization.requireOperator(input.requestingOperatorId)
        paymentPlanValidator.validate(input.values)
        val saved = savePaymentPlan.save(SavePaymentPlan.Input(input.values, Instant.now(clock)))
        return CreatePaymentPlan.Output(saved.plan)
    }
}
