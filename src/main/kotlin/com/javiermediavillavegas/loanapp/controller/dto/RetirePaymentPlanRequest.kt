package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema

/**
 * What an operator sends to retire a payment plan. `status` can be null here so that a missing one can be told apart
 * and reported; the validator then makes sure it is `RETIRED`.
 */
@Schema(description = "The change to make to a payment plan. The only one allowed is to retire it.")
data class RetirePaymentPlanRequest(
    @field:Schema(
        description = "The only value allowed is RETIRED: a plan is never made active again.",
        example = "RETIRED",
    )
    val status: String?,
)
