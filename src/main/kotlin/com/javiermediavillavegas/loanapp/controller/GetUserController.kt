package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.UserAdapter
import com.javiermediavillavegas.loanapp.controller.dto.UserResponse
import com.javiermediavillavegas.loanapp.domain.services.inports.GetUser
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

/** Reads one user. */
@RestController
@RequestMapping(USERS_PATH)
@Tag(name = USERS_TAG, description = USERS_TAG_DESCRIPTION)
class GetUserController(
    private val getUser: GetUser,
    private val adapter: UserAdapter,
) {

    @GetMapping("/{userId}")
    @Operation(
        summary = "Get a user",
        description = "Only the user themselves can read their data, an operator included: an operator sees only " +
            "their own. Anyone else is refused whether the user exists or not, so nobody learns who is registered.",
    )
    @ApiResponse(responseCode = "200", description = "The user.")
    @ApiResponse(
        responseCode = "400",
        description = "The `Requesting-User-Id` header is missing or not a number, or the id in the path is not a " +
            "number.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The requesting user is not the user asked for (`FORBIDDEN`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "The requesting user is not registered (`USER_NOT_FOUND`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun get(
        @Parameter(description = "The id of the user who makes the request, set by the gateway.", required = true)
        @RequestHeader("Requesting-User-Id") requestingUserId: Long,
        @Parameter(description = "The id of the user to read.", example = "20")
        @PathVariable userId: Long,
    ): UserResponse =
        adapter.toResponse(getUser.get(GetUser.Input(requestingUserId, userId)).user)
}
