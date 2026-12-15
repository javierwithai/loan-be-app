package com.javiermediavillavegas.loanapp.domain.model

import java.time.LocalDate

/**
 * One installment of a [LoanQuote]. Money is in cents.
 *
 * @param number its place in the schedule, from 1
 * @param dueDate the day it is due
 * @param principal the part that pays the purchase
 * @param interest the part that is interest
 */
data class QuoteInstallment(
    val number: Int,
    val dueDate: LocalDate,
    val principal: Long,
    val interest: Long,
) {
    /** What the customer pays on the due date: the principal and the interest. */
    val total: Long get() = principal + interest
}
