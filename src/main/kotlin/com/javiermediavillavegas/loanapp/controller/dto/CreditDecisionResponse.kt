package com.javiermediavillavegas.loanapp.controller.dto

import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema

/** A credit decision, as clients read it. Money is in cents. */
@Schema(description = "Whether the user could take a loan for the amount, and why not.")
data class CreditDecisionResponse(
    @field:Schema(description = "The user who would borrow.", example = "20")
    val userId: Long,
    @field:Schema(description = "The purchase asked for, in cents.", example = "10000")
    val amount: Long,
    @field:Schema(description = "`APPROVED` or `DECLINED`.", example = "APPROVED")
    val result: String,
    @field:Schema(description = "Every rule that failed. Empty when it is approved.")
    val reasons: List<CreditReasonResponse>,
)

/** One reason of a declined [CreditDecisionResponse], with the shape of an entry of `errors`. */
@Schema(description = "A rule that failed.")
data class CreditReasonResponse(
    @field:Schema(
        description = "Which rule: `AMOUNT_EXCEEDS_AVAILABLE_CREDIT`, `HAS_OVERDUE_INSTALLMENT` or " +
            "`TOO_MANY_ACTIVE_LOANS`.",
        example = "AMOUNT_EXCEEDS_AVAILABLE_CREDIT",
    )
    val code: String,
    @field:Schema(
        description = "The values the sentence is made of (`availableCredit` in cents, `maxActiveLoans`), so a " +
            "client can word its own. Left out when the rule has none.",
    )
    @get:JsonInclude(JsonInclude.Include.NON_EMPTY)
    val params: Map<String, Any>,
    @field:Schema(description = "A sentence to show to the user as it is.")
    val message: String,
)
