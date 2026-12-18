package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

/**
 * What a user sends to take a loan. Every field but the start date can be null here so that a missing one can be told
 * apart and reported; the validator then makes sure none is. The amount is a decimal so that 10.5 cents can be told
 * from 10, and the start date is read as text so that one that is not a date is reported with the rest.
 */
@Schema(description = "A loan to create. The user it belongs to is the one in the path.")
data class CreateLoanRequest(
    @field:Schema(description = "The merchant the purchase is from.", example = "1")
    val merchantId: Long?,
    @field:Schema(description = "The purchase, in cents: a whole number.", type = "integer", example = "30000")
    val amount: BigDecimal?,
    @field:Schema(description = "The code of the payment plan, in any capitals.", example = "MONTHS_3")
    val plan: String?,
    @field:Schema(
        description = "The day the loan starts, `yyyy-mm-dd`. Today when it is not given.",
        example = "2027-01-05",
    )
    val startDate: String?,
)
