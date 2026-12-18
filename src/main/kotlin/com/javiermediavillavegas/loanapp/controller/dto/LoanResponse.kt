package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

/** A loan, as clients read it. Money is in cents and dates are `yyyy-mm-dd`. */
@Schema(description = "A loan a user took, with its schedule as it was quoted.")
data class LoanResponse(
    @field:Schema(example = "1")
    val id: Long,
    @field:Schema(description = "The user it belongs to.", example = "20")
    val userId: Long,
    @field:Schema(example = "1")
    val merchantId: Long,
    @field:Schema(description = "The purchase, in cents.", example = "30000")
    val amount: Long,
    @field:Schema(description = "The day the loan starts.", example = "2026-12-18")
    val startDate: String,
    @field:Schema(description = "The code of the plan.", example = "MONTHS_3")
    val plan: String,
    val frequency: PlanFrequencyDto,
    @field:Schema(description = "Annual interest rate in basis points: 1500 is 15.00%.", example = "0")
    val aprBasisPoints: Int,
    @field:Schema(description = "`ACTIVE`.", example = "ACTIVE")
    val status: String,
    val installments: List<LoanInstallmentResponse>,
    @field:Schema(description = "The sum of the interest of all the installments, in cents.", example = "0")
    val totalInterest: Long,
    @field:Schema(description = "What the user pays in all, in cents.", example = "30000")
    val totalToPay: Long,
    @field:Schema(description = "When the loan was created, in UTC.", example = "2026-12-18T10:15:30Z")
    val createdAt: Instant,
)

/** One installment of a [LoanResponse]. */
@Schema(description = "One installment of the loan.")
data class LoanInstallmentResponse(
    @field:Schema(description = "Its place in the schedule, from 1.", example = "1")
    val number: Int,
    @field:Schema(description = "The day it is due.", example = "2027-01-31")
    val dueDate: String,
    @field:Schema(description = "The part that pays the purchase, in cents.", example = "10000")
    val principal: Long,
    @field:Schema(description = "The part that is interest, in cents.", example = "0")
    val interest: Long,
    @field:Schema(description = "What is paid on the due date, in cents.", example = "10000")
    val total: Long,
    @field:Schema(description = "`PAID`, `NOT_PAID`, or null when the state has no meaning (yet).", example = "PAID")
    val state: String?,
)
