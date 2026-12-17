package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.MerchantAdapter
import com.javiermediavillavegas.loanapp.controller.dto.MerchantResponse
import com.javiermediavillavegas.loanapp.domain.services.inports.GetMerchant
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

/** Reads one merchant. */
@RestController
@RequestMapping(MERCHANTS_PATH)
@Tag(name = MERCHANTS_TAG, description = MERCHANTS_TAG_DESCRIPTION)
class GetMerchantController(
    private val getMerchant: GetMerchant,
    private val adapter: MerchantAdapter,
) {

    @GetMapping("/{merchantId}")
    @Operation(
        summary = "Get a merchant",
        description = "Only an operator can: customers and merchants cannot find out which merchants work with us.",
    )
    @ApiResponse(responseCode = "200", description = "The merchant.")
    @ApiResponse(
        responseCode = "400",
        description = "The `Requesting-User-Id` header is missing or not a number, or the id in the path is not a " +
            "number.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The caller is not an operator (`FORBIDDEN`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "No merchant has that id (`MERCHANT_NOT_FOUND`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun get(
        @Parameter(
            description = "The id of the user who makes the request, set by the gateway. Must be an operator.",
            required = true,
        )
        @RequestHeader("Requesting-User-Id") userId: Long,
        @Parameter(description = "The id of the merchant to read.", example = "5")
        @PathVariable merchantId: Long,
    ): MerchantResponse =
        adapter.toResponse(getMerchant.get(GetMerchant.Input(userId, merchantId)).merchant)
}
