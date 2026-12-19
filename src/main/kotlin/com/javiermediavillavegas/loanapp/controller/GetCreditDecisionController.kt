package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.CreditDecisionAdapter
import com.javiermediavillavegas.loanapp.controller.dto.CreditDecisionResponse
import com.javiermediavillavegas.loanapp.controller.validator.CreditDecisionQueryValidator
import com.javiermediavillavegas.loanapp.domain.services.inports.DecideCredit
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/** Tells whether a user could take a loan for an amount. */
@RestController
@RequestMapping(CREDIT_DECISIONS_PATH)
@Tag(name = CREDIT_DECISIONS_TAG, description = CREDIT_DECISIONS_TAG_DESCRIPTION)
class GetCreditDecisionController(
    private val decideCredit: DecideCredit,
    private val queryValidator: CreditDecisionQueryValidator,
    private val adapter: CreditDecisionAdapter,
) {

    @GetMapping
    @Operation(
        summary = "Ask whether a user could take a loan",
        description = "Whether the user could take a loan for the amount, worked out now from their credit limit and " +
            "their loans. It stores nothing and creates no loan. A decline is an answer, not an error: `result` is " +
            "`DECLINED` and `reasons` lists every rule that failed, not only the first. Only that user can ask: " +
            "being an operator gives no access to anyone else's decision.",
    )
    @ApiResponse(responseCode = "200", description = "The decision, approved or declined.")
    @ApiResponse(
        responseCode = "400",
        description = "The `Requesting-User-Id` header is missing or not a number, the user of the path is not a " +
            "number, `amount` is missing or not a number, or `amount` is not greater than 0.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The requesting user is not the user of the path (`FORBIDDEN`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "The user is not registered (`USER_NOT_FOUND`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun decide(
        @Parameter(description = "The id of the user who makes the request, set by the gateway.", required = true)
        @RequestHeader("Requesting-User-Id") requestingUserId: Long,
        @Parameter(description = "The user who would borrow.", example = "20")
        @PathVariable userId: Long,
        @Parameter(description = "The purchase, in cents. Required.", example = "10000")
        @RequestParam(required = false) amount: String?,
    ): CreditDecisionResponse {
        val query = queryValidator.read(amount)
        val input = DecideCredit.Input(requestingUserId, userId, adapter.toValues(query))
        return adapter.toResponse(decideCredit.decide(input).decision)
    }
}
