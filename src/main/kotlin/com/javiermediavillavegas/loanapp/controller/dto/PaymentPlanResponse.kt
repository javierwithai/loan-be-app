package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

/** A payment plan, as clients read it. */
@Schema(description = "A payment plan: one way to split a purchase.")
data class PaymentPlanResponse(
    @field:Schema(example = "1")
    val id: Long,
    @field:Schema(example = "PAY_IN_4")
    val code: String,
    @field:Schema(example = "Pay in 4")
    val name: String,
    @field:Schema(example = "4")
    val installments: Int,
    val frequency: PlanFrequencyDto,
    @field:Schema(description = "Annual interest rate in basis points: 1500 is 15.00%.", example = "0")
    val aprBasisPoints: Int,
    @field:Schema(description = "Smallest purchase accepted, in cents.", example = "5000")
    val minAmount: Long,
    @field:Schema(description = "Largest purchase accepted, in cents.", example = "100000")
    val maxAmount: Long,
    @field:Schema(description = "ACTIVE or RETIRED.", example = "ACTIVE")
    val status: String,
    @field:Schema(description = "When it was created, in UTC.", example = "2026-12-14T10:15:30Z")
    val createdAt: Instant,
)
