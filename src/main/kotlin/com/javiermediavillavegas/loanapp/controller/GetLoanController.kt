package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.LoanAdapter
import com.javiermediavillavegas.loanapp.controller.dto.LoanResponse
import com.javiermediavillavegas.loanapp.domain.services.inports.GetLoan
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
import org.springframework.web.bind.annotation.RestController

/** Reads a loan of a user. */
@RestController
@RequestMapping(LOANS_PATH)
@Tag(name = LOANS_TAG, description = LOANS_TAG_DESCRIPTION)
class GetLoanController(
    private val getLoan: GetLoan,
    private val adapter: LoanAdapter,
) {

    @GetMapping("/{loanId}")
    @Operation(
        summary = "Get a loan of a user",
        description = "The loan with its installments, as it was quoted. Only the user it belongs to can read it: a " +
            "loan of another user is answered exactly as one that does not exist.",
    )
    @ApiResponse(responseCode = "200", description = "The loan, with its installments.")
    @ApiResponse(
        responseCode = "400",
        description = "The `Requesting-User-Id` header is missing or not a number, or the user or the loan of the " +
            "path is not a number.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The requesting user is not the user of the path (`FORBIDDEN`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "No loan of the user has that id (`LOAN_NOT_FOUND`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun get(
        @Parameter(description = "The id of the user who makes the request, set by the gateway.", required = true)
        @RequestHeader("Requesting-User-Id") requestingUserId: Long,
        @Parameter(description = "The user the loan belongs to.", example = "20")
        @PathVariable userId: Long,
        @Parameter(description = "The loan.", example = "1")
        @PathVariable loanId: Long,
    ): LoanResponse =
        adapter.toResponse(getLoan.get(GetLoan.Input(requestingUserId, userId, loanId)).loan)
}
