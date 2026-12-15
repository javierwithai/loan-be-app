package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.AmountNotAllowedForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.LoanQuote
import java.time.LocalDate

/** Tells a customer how a purchase would be paid with a payment plan. It stores nothing, and anyone can ask. */
fun interface QuoteLoan {

    /**
     * The schedule of a purchase of [Input.amount] cents with the plan that has [Input.planCode].
     *
     * @throws ValidationFailedException if the amount is not greater than 0 or the start date is in the past
     * @throws PaymentPlanCodeNotFoundException if no plan has that code
     * @throws PaymentPlanRetiredException if the plan is retired
     * @throws AmountNotAllowedForPlanException if the amount is outside the plan's limits
     * @throws AmountTooSmallForPlanException if an installment would pay 0 or less of the purchase
     */
    fun quote(input: Input): Output

    /** @param startDate the day of the purchase, or `null` for today (UTC) */
    data class Input(val planCode: String, val amount: Long, val startDate: LocalDate?)

    data class Output(val quote: LoanQuote)
}
