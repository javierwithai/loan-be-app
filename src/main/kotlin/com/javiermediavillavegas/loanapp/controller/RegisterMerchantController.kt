package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.MerchantAdapter
import com.javiermediavillavegas.loanapp.controller.dto.MerchantResponse
import com.javiermediavillavegas.loanapp.controller.dto.RegisterMerchantRequest
import com.javiermediavillavegas.loanapp.controller.validator.RegisterMerchantRequestValidator
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterMerchant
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
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Registers merchants. */
@RestController
@RequestMapping(MERCHANTS_PATH)
@Tag(name = MERCHANTS_TAG, description = MERCHANTS_TAG_DESCRIPTION)
class RegisterMerchantController(
    private val registerMerchant: RegisterMerchant,
    private val requestValidator: RegisterMerchantRequestValidator,
    private val adapter: MerchantAdapter,
) {

    @PostMapping
    @Operation(
        summary = "Register a merchant",
        description = "Only an operator can: merchants are not users and cannot register themselves. Two merchants " +
            "can have the same name.",
    )
    @ApiResponse(responseCode = "201", description = "The merchant was registered. `Location` points to it.")
    @ApiResponse(
        responseCode = "400",
        description = "The name is missing or has a wrong type, it breaks a rule, the `Idempotency-Key` header is " +
            "missing, blank or longer than 64 characters, or the `Requesting-User-Id` header is missing or not a " +
            "number.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The caller is not an operator (`FORBIDDEN`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "409",
        description = "An operation was already done with that `Idempotency-Key`, so nothing was done now " +
            "(`OPERATION_ALREADY_PERFORMED`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun register(
        @Parameter(
            description = "The id of the user who makes the request, set by the gateway. Must be an operator.",
            required = true,
        )
        @RequestHeader("Requesting-User-Id") userId: Long,
        @Parameter(
            description = "The key of this operation, made up by the caller. An operation that was done with it is " +
                "not done again.",
            required = true,
        )
        @RequestHeader("Idempotency-Key") idempotencyKey: String,
        @RequestBody request: RegisterMerchantRequest,
        httpRequest: HttpServletRequest,
    ): ResponseEntity<MerchantResponse> {
        requestValidator.validate(request)
        val merchant = registerMerchant.register(adapter.toRegisterInput(userId, idempotencyKey, request)).merchant
        val location = URI.create("${httpRequest.contextPath}$MERCHANTS_PATH/${merchant.id}")
        return ResponseEntity.created(location).body(adapter.toResponse(merchant))
    }
}
