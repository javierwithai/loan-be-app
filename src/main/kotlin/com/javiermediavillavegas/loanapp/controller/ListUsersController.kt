package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.UserAdapter
import com.javiermediavillavegas.loanapp.controller.dto.UserResponse
import com.javiermediavillavegas.loanapp.domain.services.inports.ListUsers
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Lists every user. */
@RestController
@RequestMapping(USERS_PATH)
@Tag(name = USERS_TAG, description = USERS_TAG_DESCRIPTION)
class ListUsersController(
    private val listUsers: ListUsers,
    private val adapter: UserAdapter,
) {

    @GetMapping
    @Operation(
        summary = "List the users",
        description = "Every registered user, newest first, without pages or filters. Only an operator can: it is " +
            "the one operation that shows an operator other users' data.",
    )
    @ApiResponse(responseCode = "200", description = "The users, newest first. Empty when nobody is registered.")
    @ApiResponse(
        responseCode = "400",
        description = "The `Requesting-User-Id` header is missing or not a number.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The requesting user is not an operator (`FORBIDDEN`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun list(
        @Parameter(description = "The id of the user who makes the request, set by the gateway.", required = true)
        @RequestHeader("Requesting-User-Id") requestingUserId: Long,
    ): List<UserResponse> =
        listUsers.list(ListUsers.Input(requestingUserId)).users.map(adapter::toResponse)
}
