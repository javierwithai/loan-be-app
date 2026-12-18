package com.javiermediavillavegas.loanapp.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * A loan a user took for a purchase from a merchant. Its schedule is saved as it was quoted and never recalculated.
 * Money is in cents.
 *
 * @param amount the purchase
 * @param startDate the day the loan starts; the first due date is counted from it
 * @param planCode the code of the plan, with its terms (frequency and rate) copied as they were
 * @param aprBasisPoints the plan's yearly interest rate, in hundredths of a percent
 * @param installments the installments, in order
 */
data class Loan(
    val id: Long,
    val userId: Long,
    val merchantId: Long,
    val amount: Long,
    val startDate: LocalDate,
    val planCode: String,
    val frequency: PlanFrequency,
    val aprBasisPoints: Int,
    val status: LoanStatus,
    val installments: List<LoanInstallment>,
    val createdAt: Instant,
) {
    /** The sum of the interest of all the installments. */
    val totalInterest: Long get() = installments.sumOf { it.interest }

    /** What the user pays in all: the sum of the totals of all the installments. */
    val totalToPay: Long get() = installments.sumOf { it.total }
}
