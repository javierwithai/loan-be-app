package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan

/** Reads one payment plan, active or retired. Plans are public data: anyone can read them. */
fun interface GetPaymentPlan {

    /** @throws PaymentPlanNotFoundException if no plan has that id */
    fun get(input: Input): Output

    data class Input(val planId: Long)

    data class Output(val plan: PaymentPlan)
}
