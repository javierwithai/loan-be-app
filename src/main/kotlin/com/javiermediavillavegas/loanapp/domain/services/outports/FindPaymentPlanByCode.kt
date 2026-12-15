package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan

/** Looks for a payment plan by its code, without telling upper from lower case. */
fun interface FindPaymentPlanByCode {

    fun find(input: Input): Output

    data class Input(val code: String)

    /** The plan, active or retired, or `null` if no plan has that code. */
    data class Output(val plan: PaymentPlan?)
}
