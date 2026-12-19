package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.LoanAdapter
import com.javiermediavillavegas.loanapp.controller.dto.CreateLoanRequest
import com.javiermediavillavegas.loanapp.controller.dto.LoanResponse
import com.javiermediavillavegas.loanapp.controller.validator.CreateLoanRequestValidator
import com.javiermediavillavegas.loanapp.domain.services.inports.CreateLoan
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import java.net.URI
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Creates loans. */
@RestController
@RequestMapping(LOANS_PATH)
@Tag(name = LOANS_TAG, description = LOANS_TAG_DESCRIPTION)
class CreateLoanController(
    private val createLoan: CreateLoan,
    private val requestValidator: CreateLoanRequestValidator,
    private val adapter: LoanAdapter,
) {

    @PostMapping
    @Operation(
        summary = "Take a loan",
        description = "The user picks a payment plan for a purchase from a merchant, and a loan is created with the " +
            "schedule the quote gives for it, starting on the day given or today. Nothing is charged. Only the user " +
            "can do it for themself, and a retry with the same `Idempotency-Key` is not done twice.",
    )
    @ApiResponse(responseCode = "201", description = "The loan was created. `Location` points to it.")
    @ApiResponse(
        responseCode = "400",
        description = "A field or a header is missing or has a wrong type, the amount has decimals, the start " +
            "date is not a date, or a value breaks a rule: the amount is not greater than $0.00, the start date " +
            "is in the past, or the `Idempotency-Key` header is blank or longer than 64 characters." +
            ERRORS_DESCRIPTION,
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The requesting user is not the user of the path (`FORBIDDEN`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "The user is not registered (`USER_NOT_FOUND`), no merchant has that id " +
            "(`MERCHANT_NOT_FOUND`), or no plan has that code (`PLAN_NOT_FOUND`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "409",
        description = "An operation was already done with that `Idempotency-Key`, so nothing was done now " +
            "(`OPERATION_ALREADY_PERFORMED`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "422",
        description = "The plan is retired (`PLAN_RETIRED`), the amount is outside the plan's limits " +
            "(`AMOUNT_NOT_ALLOWED_FOR_PLAN`, with the limits in cents in `params`), or the purchase is too small to " +
            "split with the plan (`AMOUNT_TOO_SMALL_FOR_PLAN`), or the credit decision declines the loan " +
            "(`CREDIT_DECLINED`: `reasons` lists every rule that failed, with its `code`, `params` and `message`). " +
            "Nothing is saved and the request key stays unused, so it can be sent again.",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun create(
        @Parameter(description = "The id of the user who makes the request, set by the gateway.", required = true)
        @RequestHeader("Requesting-User-Id") requestingUserId: Long,
        @Parameter(
            description = "The key of this operation, made up by the caller. An operation that was done with it is " +
                "not done again.",
            required = true,
        )
        @RequestHeader("Idempotency-Key") idempotencyKey: String,
        @Parameter(description = "The user who takes the loan.", example = "20")
        @PathVariable userId: Long,
        @RequestBody request: CreateLoanRequest,
        httpRequest: HttpServletRequest,
    ): ResponseEntity<LoanResponse> {
        requestValidator.validate(request)
        val loan = createLoan.create(adapter.toCreateInput(requestingUserId, userId, idempotencyKey, request)).loan
        val location = URI.create("${httpRequest.contextPath}$USERS_PATH/${loan.userId}/loans/${loan.id}")
        return ResponseEntity.created(location).body(adapter.toResponse(loan))
    }
}
