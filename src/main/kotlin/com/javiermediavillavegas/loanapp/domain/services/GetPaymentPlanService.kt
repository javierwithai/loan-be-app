package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.services.inports.GetPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Reads one payment plan. */
@Service
@Transactional(readOnly = true)
class GetPaymentPlanService(private val findPaymentPlan: FindPaymentPlan) : GetPaymentPlan {

    override fun get(input: GetPaymentPlan.Input): GetPaymentPlan.Output {
        val plan = findPaymentPlan.find(FindPaymentPlan.Input(input.planId)).plan
            ?: throw PaymentPlanNotFoundException(input.planId)
        return GetPaymentPlan.Output(plan)
    }
}
