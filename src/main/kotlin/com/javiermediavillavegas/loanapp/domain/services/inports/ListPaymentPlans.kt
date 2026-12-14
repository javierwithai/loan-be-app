package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan

/** Lists the payment plans a customer can choose from. Plans are public data, except the retired ones. */
fun interface ListPaymentPlans {

    /**
     * Lists the active plans, ordered by code; with [Input.includeRetired] the retired ones too. With an
     * [Input.amount], only the plans that accept it.
     *
     * @throws ForbiddenException if the retired ones are asked for and the caller is not an operator
     * @throws ValidationFailedException if the amount is not valid
     */
    fun list(input: Input): Output

    /** [requestingOperatorId] is only needed to include the retired plans. */
    data class Input(val requestingOperatorId: Long?, val includeRetired: Boolean, val amount: Long?)

    data class Output(val plans: List<PaymentPlan>)
}
