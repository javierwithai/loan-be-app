package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.services.inports.CreatePaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.inports.GetPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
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
    private val findPaymentPlan: FindPaymentPlan,
    private val operatorAuthorization: OperatorAuthorization,
    private val paymentPlanValidator: PaymentPlanValidator,
    private val clock: Clock,
) : CreatePaymentPlan, GetPaymentPlan {

    override fun create(input: CreatePaymentPlan.Input): CreatePaymentPlan.Output {
        operatorAuthorization.requireOperator(input.requestingOperatorId)
        paymentPlanValidator.validate(input.values)
        val saved = savePaymentPlan.save(SavePaymentPlan.Input(input.values, Instant.now(clock)))
        return CreatePaymentPlan.Output(saved.plan)
    }

    override fun get(input: GetPaymentPlan.Input): GetPaymentPlan.Output {
        val plan = findPaymentPlan.find(FindPaymentPlan.Input(input.planId)).plan
            ?: throw PaymentPlanNotFoundException(input.planId)
        return GetPaymentPlan.Output(plan)
    }
}
