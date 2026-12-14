package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus

/** Looks for the payment plans that have one of some statuses. */
fun interface FindPaymentPlans {

    fun find(input: Input): Output

    data class Input(val statuses: Set<PlanStatus>)

    /** The plans, ordered by code. */
    data class Output(val plans: List<PaymentPlan>)
}
