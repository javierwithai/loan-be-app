package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.ListPaymentPlans
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlans
import com.javiermediavillavegas.loanapp.domain.validators.PaymentPlanFilterValidator
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Lists payment plans. */
@Service
@Transactional(readOnly = true)
class ListPaymentPlansService(
    private val findPaymentPlans: FindPaymentPlans,
    private val operatorAuthorization: OperatorAuthorization,
    private val paymentPlanFilterValidator: PaymentPlanFilterValidator,
) : ListPaymentPlans {

    override fun list(input: ListPaymentPlans.Input): ListPaymentPlans.Output {
        if (input.includeRetired) {
            operatorAuthorization.requireOperator(input.requestingOperatorId)
        }
        paymentPlanFilterValidator.validate(input.amount)
        val statuses = if (input.includeRetired) ALL_STATUSES else ACTIVE_ONLY
        val plans = findPaymentPlans.find(FindPaymentPlans.Input(statuses)).plans
        val amount = input.amount
        return ListPaymentPlans.Output(if (amount == null) plans else plans.filter { it.accepts(amount) })
    }

    private companion object {
        val ACTIVE_ONLY = setOf(PlanStatus.ACTIVE)
        val ALL_STATUSES = setOf(PlanStatus.ACTIVE, PlanStatus.RETIRED)
    }
}
