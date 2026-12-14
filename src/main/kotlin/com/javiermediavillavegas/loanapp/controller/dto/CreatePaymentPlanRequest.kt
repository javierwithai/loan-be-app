package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema

/**
 * What an operator sends to create a payment plan. Every field can be null here so that a missing one can be told
 * apart and reported; the validator then makes sure none is.
 */
@Schema(description = "A payment plan to create.")
data class CreatePaymentPlanRequest(
    @field:Schema(
        description = "Unique code, capital letters, digits and _, starting with a letter.",
        example = "PAY_IN_4",
    )
    val code: String?,
    @field:Schema(description = "What the customer sees.", example = "Pay in 4")
    val name: String?,
    @field:Schema(description = "How many payments, from 1 to 60.", example = "4")
    val installments: Int?,
    @field:Schema(description = "How often the payments are due.")
    val frequency: PlanFrequencyDto?,
    @field:Schema(description = "Annual interest rate in basis points, from 0 to 3600: 1500 is 15.00%.", example = "0")
    val aprBasisPoints: Int?,
    @field:Schema(description = "Smallest purchase the plan accepts, in cents.", example = "5000")
    val minAmount: Long?,
    @field:Schema(description = "Largest purchase the plan accepts, in cents.", example = "100000")
    val maxAmount: Long?,
)
