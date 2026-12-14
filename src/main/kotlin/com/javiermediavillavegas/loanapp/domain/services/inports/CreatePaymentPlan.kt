package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues

/** Creates a payment plan. Only an operator can. */
fun interface CreatePaymentPlan {

    /**
     * Creates the plan, active, with the creation date from the clock.
     *
     * @throws ForbiddenException if the caller is not an operator
     * @throws ValidationFailedException if the values are not valid
     * @throws PaymentPlanCodeAlreadyExistsException if the code is taken
     */
    fun create(input: Input): Output

    data class Input(val requestingOperatorId: Long, val values: PaymentPlanValues)

    data class Output(val plan: PaymentPlan)
}
