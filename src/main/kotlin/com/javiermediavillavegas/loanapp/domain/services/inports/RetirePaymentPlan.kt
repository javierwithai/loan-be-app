package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan

/** Retires a payment plan, so customers cannot choose it any more. Only an operator can. */
fun interface RetirePaymentPlan {

    /**
     * Retires the plan and answers it, retired.
     *
     * @throws ForbiddenException if the caller is not an operator
     * @throws PaymentPlanNotFoundException if no plan has that id
     * @throws PaymentPlanAlreadyRetiredException if the plan is already retired, also if another request retires it at
     * the same time
     */
    fun retire(input: Input): Output

    data class Input(val requestingOperatorId: Long, val planId: Long)

    data class Output(val plan: PaymentPlan)
}
