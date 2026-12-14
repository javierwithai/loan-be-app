package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.services.inports.RetirePaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.MarkPaymentPlanRetired
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Retires payment plans. */
@Service
@Transactional
class RetirePaymentPlanService(
    private val findPaymentPlan: FindPaymentPlan,
    private val markPaymentPlanRetired: MarkPaymentPlanRetired,
    private val operatorAuthorization: OperatorAuthorization,
) : RetirePaymentPlan {

    override fun retire(input: RetirePaymentPlan.Input): RetirePaymentPlan.Output {
        operatorAuthorization.requireOperator(input.requestingUserId)
        val plan = findPaymentPlan.find(FindPaymentPlan.Input(input.planId)).plan
            ?: throw PaymentPlanNotFoundException(input.planId)
        val retired = plan.retire()
        if (!markPaymentPlanRetired.markRetired(MarkPaymentPlanRetired.Input(plan.id)).retired) {
            // Another request retired it between our read and our update.
            throw PaymentPlanAlreadyRetiredException(plan.id)
        }
        LOG.info("Payment plan {} ({}) retired by user {}", retired.id, retired.code, input.requestingUserId)
        return RetirePaymentPlan.Output(retired)
    }

    private companion object {
        val LOG = LoggerFactory.getLogger(RetirePaymentPlanService::class.java)
    }
}
