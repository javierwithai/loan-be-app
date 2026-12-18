package com.javiermediavillavegas.loanapp.domain.model

import java.time.LocalDate

/**
 * The values a loan is asked for with, as given, before they are checked. Who takes it comes apart: it is the signed-in
 * user.
 *
 * @param amount the purchase, in cents
 * @param planCode the code of the payment plan
 * @param startDate the day the loan starts, or null for today
 */
data class LoanValues(
    val merchantId: Long,
    val amount: Long,
    val planCode: String,
    val startDate: LocalDate?,
)
