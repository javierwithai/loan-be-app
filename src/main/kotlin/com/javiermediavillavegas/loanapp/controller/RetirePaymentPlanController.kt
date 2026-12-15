package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.PaymentPlanAdapter
import com.javiermediavillavegas.loanapp.controller.dto.PaymentPlanResponse
import com.javiermediavillavegas.loanapp.controller.dto.RetirePaymentPlanRequest
import com.javiermediavillavegas.loanapp.controller.validator.RetirePaymentPlanRequestValidator
import com.javiermediavillavegas.loanapp.domain.services.inports.RetirePaymentPlan
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Retires payment plans. */
@RestController
@RequestMapping(PAYMENT_PLANS_PATH)
@Tag(name = PAYMENT_PLANS_TAG, description = PAYMENT_PLANS_TAG_DESCRIPTION)
class RetirePaymentPlanController(
    private val retirePaymentPlan: RetirePaymentPlan,
    private val requestValidator: RetirePaymentPlanRequestValidator,
    private val adapter: PaymentPlanAdapter,
) {

    @PatchMapping("/{planId}")
    @Operation(
        summary = "Retire a payment plan",
        description = "Only an operator can. The only change the API allows is to retire a plan, so customers cannot " +
            "choose it any more; a plan is never edited, deleted or made active again, and its code stays taken.",
    )
    @ApiResponse(responseCode = "200", description = "The plan, now retired.")
    @ApiResponse(
        responseCode = "400",
        description = "`status` is missing or is not `RETIRED`, the id in the path is not a number, or the " +
            "`Requesting-User-Id` header is missing or not a number.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The caller is not an operator.",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "No plan has that id (`PLAN_NOT_FOUND`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "409",
        description = "The plan is already retired (`PLAN_ALREADY_RETIRED`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun retire(
        @Parameter(
            description = "The id of the user who makes the request, set by the gateway. Must be an operator.",
            required = true,
        )
        @RequestHeader("Requesting-User-Id") userId: Long,
        @Parameter(description = "The id of the plan.", example = "1")
        @PathVariable planId: Long,
        @RequestBody request: RetirePaymentPlanRequest,
    ): PaymentPlanResponse {
        requestValidator.validate(request)
        return adapter.toResponse(retirePaymentPlan.retire(adapter.toRetireInput(userId, planId)).plan)
    }
}
