package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import java.time.Instant

/** Stores a new payment plan. */
fun interface SavePaymentPlan {

    /**
     * Stores the plan as active and gives it its id.
     *
     * @throws PaymentPlanCodeAlreadyExistsException if another plan, retired or not, has the same code
     */
    fun save(input: Input): Output

    data class Input(val values: PaymentPlanValues, val createdAt: Instant)

    data class Output(val plan: PaymentPlan)
}
