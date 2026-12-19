package com.javiermediavillavegas.loanapp.domain.model

import java.time.LocalDate

/**
 * One installment of a [Loan]. Money is in cents.
 *
 * @param number its place in the schedule, from 1
 * @param dueDate the day it is due
 * @param principal the part that pays the purchase
 * @param interest the part that is interest
 * @param state whether it was paid, or null when it is not paid yet and not due
 */
data class LoanInstallment(
    val number: Int,
    val dueDate: LocalDate,
    val principal: Long,
    val interest: Long,
    val state: InstallmentState?,
) {
    /** What the user pays on the due date: the principal and the interest. */
    val total: Long get() = principal + interest
}
