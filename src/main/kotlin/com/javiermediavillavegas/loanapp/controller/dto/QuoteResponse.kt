package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema

/** The schedule of a purchase paid with a plan, as clients read it. Money is in cents and dates are `yyyy-mm-dd`. */
@Schema(description = "How a purchase would be paid with a payment plan.")
data class QuoteResponse(
    @field:Schema(description = "The purchase, in cents.", example = "30000")
    val amount: Long,
    @field:Schema(description = "The code of the plan.", example = "MONTHS_3")
    val plan: String,
    val frequency: PlanFrequencyDto,
    @field:Schema(description = "Annual interest rate in basis points: 1500 is 15.00%.", example = "0")
    val aprBasisPoints: Int,
    @field:Schema(description = "The day of the purchase.", example = "2026-03-20")
    val startDate: String,
    val installments: List<QuoteInstallmentResponse>,
    @field:Schema(description = "The sum of the interest of all the installments, in cents.", example = "0")
    val totalInterest: Long,
    @field:Schema(description = "What the customer pays in all, in cents.", example = "30000")
    val totalToPay: Long,
    @field:Schema(description = "Things about the schedule that the user could not guess. Empty when there are none.")
    val notices: List<NoticeResponse>,
)

/** One installment of a [QuoteResponse]. */
@Schema(description = "One installment of the schedule.")
data class QuoteInstallmentResponse(
    @field:Schema(description = "Its place in the schedule, from 1.", example = "1")
    val number: Int,
    @field:Schema(description = "The day it is due.", example = "2026-04-30")
    val dueDate: String,
    @field:Schema(description = "The part that pays the purchase, in cents.", example = "10000")
    val principal: Long,
    @field:Schema(description = "The part that is interest, in cents.", example = "0")
    val interest: Long,
    @field:Schema(description = "What is paid on the due date, in cents.", example = "10000")
    val total: Long,
)

/** Something the user should be told about a [QuoteResponse], like an entry of `errors` but for a success. */
@Schema(description = "Something to tell the user about the schedule.")
data class NoticeResponse(
    @field:Schema(description = "What it is about.", example = "FIRST_INSTALLMENT_POSTPONED")
    val code: String,
    @field:Schema(description = "The values the sentence is made of, so a client can word its own.")
    val params: Map<String, String>,
    @field:Schema(description = "A sentence to show to the user as it is.")
    val message: String,
)
