package com.javiermediavillavegas.loanapp.domain.model

import java.time.LocalDate

/**
 * The schedule of a purchase paid with a payment plan: what was asked, and each installment. Money is in cents.
 *
 * @param amount the purchase
 * @param planCode the code of the plan
 * @param frequency how often the installments are due
 * @param aprBasisPoints the plan's yearly interest rate, in hundredths of a percent
 * @param startDate the day the purchase is made
 * @param installments the installments, in order
 * @param postponedFrom the due date the first installment would have had without the 15-day rule of the monthly
 * plans, or null when the rule did not apply
 */
data class LoanQuote(
    val amount: Long,
    val planCode: String,
    val frequency: PlanFrequency,
    val aprBasisPoints: Int,
    val startDate: LocalDate,
    val installments: List<QuoteInstallment>,
    val postponedFrom: LocalDate?,
) {
    /** The sum of the interest of all the installments. */
    val totalInterest: Long get() = installments.sumOf { it.interest }

    /** What the customer pays in all: the sum of the totals of all the installments. */
    val totalToPay: Long get() = installments.sumOf { it.total }
}
