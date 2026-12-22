package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.UserAdapter
import com.javiermediavillavegas.loanapp.controller.dto.RegisterUserRequest
import com.javiermediavillavegas.loanapp.controller.dto.UserResponse
import com.javiermediavillavegas.loanapp.controller.validator.RegisterUserRequestValidator
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterUser
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import java.net.URI
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Registers users. */
@RestController
@RequestMapping(USERS_PATH)
@Tag(name = USERS_TAG, description = USERS_TAG_DESCRIPTION)
class RegisterUserController(
    private val registerUser: RegisterUser,
    private val requestValidator: RegisterUserRequestValidator,
    private val adapter: UserAdapter,
) {

    @PostMapping
    @Operation(
        summary = "Register a user",
        description = "Called by the login application, which keeps the password, once for each new user. The id " +
            "is optional: if it is given, the user is registered with it; if not, the service assigns the next free " +
            "one, always above 500 (the ids up to 500 are kept for special users). It needs no user header, as the " +
            "user is not signed in yet: it must be reachable only by the login application. A user who is not an " +
            "operator is a customer. The credit limit is the default one.",
    )
    @ApiResponse(responseCode = "201", description = "The user was registered. `Location` points to it.")
    @ApiResponse(
        responseCode = "400",
        description = "A field is missing or has a wrong type, the age has decimals, or a value breaks a rule (the " +
            "`errors` list has every problem of its kind; the id may be left out, but if it is there it is a " +
            "number).$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "409",
        description = "The id is already registered (`USER_ALREADY_REGISTERED`), or another user has the email, " +
            "whatever its capitals (`EMAIL_ALREADY_REGISTERED`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun register(
        @RequestBody request: RegisterUserRequest,
        httpRequest: HttpServletRequest,
    ): ResponseEntity<UserResponse> {
        requestValidator.validate(request)
        val user = registerUser.register(adapter.toRegisterInput(request)).user
        val location = URI.create("${httpRequest.contextPath}$USERS_PATH/${user.id}")
        return ResponseEntity.created(location).body(adapter.toResponse(user))
    }
}
