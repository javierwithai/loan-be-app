package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.LoanAdapter
import com.javiermediavillavegas.loanapp.controller.dto.LoanResponse
import com.javiermediavillavegas.loanapp.domain.services.inports.ListLoans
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

/** Lists the loans of a user. */
@RestController
@RequestMapping(LOANS_PATH)
@Tag(name = LOANS_TAG, description = LOANS_TAG_DESCRIPTION)
class ListLoansController(
    private val listLoans: ListLoans,
    private val adapter: LoanAdapter,
) {

    @GetMapping
    @Operation(
        summary = "List the loans of a user",
        description = "All the loans of the user, newest first, each with its installments. Only that user can: " +
            "being an operator gives no access to anyone else's loans. A user with no loans gets an empty list.",
    )
    @ApiResponse(responseCode = "200", description = "The loans of the user, newest first. Empty when there are none.")
    @ApiResponse(
        responseCode = "400",
        description = "The `Requesting-User-Id` header is missing or not a number, or the user of the path is not a " +
            "number.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The requesting user is not the user of the path (`FORBIDDEN`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun list(
        @Parameter(description = "The id of the user who makes the request, set by the gateway.", required = true)
        @RequestHeader("Requesting-User-Id") requestingUserId: Long,
        @Parameter(description = "The user whose loans are listed.", example = "20")
        @PathVariable userId: Long,
    ): List<LoanResponse> =
        listLoans.list(ListLoans.Input(requestingUserId, userId)).loans.map(adapter::toResponse)
}
