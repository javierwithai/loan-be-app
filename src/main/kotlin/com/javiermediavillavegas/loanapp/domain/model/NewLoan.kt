package com.javiermediavillavegas.loanapp.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * A loan that is going to be stored: a [Loan] without its id, which the repository assigns. Money is in cents.
 *
 * @param startDate the day the loan starts; the first due date is counted from it
 * @param planCode the code of the plan, with its terms (frequency and rate) copied as they were
 * @param installments the installments, in order, with no state
 */
data class NewLoan(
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
)
