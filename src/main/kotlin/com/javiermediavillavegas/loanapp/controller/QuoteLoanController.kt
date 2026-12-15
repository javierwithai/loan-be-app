package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.QuoteAdapter
import com.javiermediavillavegas.loanapp.controller.dto.QuoteResponse
import com.javiermediavillavegas.loanapp.controller.validator.QuoteQueryValidator
import com.javiermediavillavegas.loanapp.domain.services.inports.QuoteLoan
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/** Quotes a purchase: the schedule of installments of a payment plan. */
@RestController
@RequestMapping(QUOTES_PATH)
@Tag(name = QUOTES_TAG, description = QUOTES_TAG_DESCRIPTION)
class QuoteLoanController(
    private val quoteLoan: QuoteLoan,
    private val queryValidator: QuoteQueryValidator,
    private val adapter: QuoteAdapter,
) {

    @GetMapping
    @Operation(
        summary = "Quote a purchase",
        description = "The schedule of a purchase paid with a plan: when each installment is due, and how much of it " +
            "pays the purchase and how much is interest. Anyone can ask, no header is needed. It stores nothing. " +
            "The `notices` say what the user could not guess, e.g. that the first installment of a monthly plan " +
            "moved to the next month because fewer than 15 days were left in the month of the start date.",
    )
    @ApiResponse(responseCode = "200", description = "The schedule.")
    @ApiResponse(
        responseCode = "400",
        description = "`amount` or `plan` is missing, `amount` is not a number, `startDate` is not a date, " +
            "`amount` is not greater than 0, or `startDate` is in the past.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "No plan has that code (`PLAN_NOT_FOUND`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "422",
        description = "The plan is retired (`PLAN_RETIRED`), the amount is outside the plan's limits " +
            "(`AMOUNT_NOT_ALLOWED_FOR_PLAN`, with `params` `minAmount` and `maxAmount` in cents) or too small to " +
            "split with the plan (`AMOUNT_TOO_SMALL_FOR_PLAN`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun quote(
        @Parameter(description = "The purchase, in cents. Required.", example = "30000")
        @RequestParam(required = false) amount: String?,
        @Parameter(description = "The code of the plan, in upper or lower case. Required.", example = "MONTHS_3")
        @RequestParam(required = false) plan: String?,
        @Parameter(description = "The day of the purchase, `yyyy-mm-dd`. Default: today (UTC).", example = "2026-03-20")
        @RequestParam(required = false) startDate: String?,
    ): QuoteResponse {
        val query = queryValidator.read(amount, plan, startDate)
        return adapter.toResponse(quoteLoan.quote(adapter.toInput(query)).quote)
    }
}
