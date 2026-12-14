package com.javiermediavillavegas.loanapp.domain.services.outports

/** Stores that a payment plan is retired. */
fun interface MarkPaymentPlanRetired {

    fun markRetired(input: Input): Output

    data class Input(val planId: Long)

    /**
     * `false` if the plan was not active when it was marked: another request retired it first, or it does not exist.
     */
    data class Output(val retired: Boolean)
}
