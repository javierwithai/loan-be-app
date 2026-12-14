package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan

/** Looks for a payment plan by its id. */
fun interface FindPaymentPlan {

    fun find(input: Input): Output

    data class Input(val planId: Long)

    /** The plan, active or retired, or `null` if no plan has that id. */
    data class Output(val plan: PaymentPlan?)
}
