package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.PaymentPlanAdapter
import com.javiermediavillavegas.loanapp.controller.dto.PaymentPlanResponse
import com.javiermediavillavegas.loanapp.domain.services.inports.GetPaymentPlan
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Reads one payment plan. */
@RestController
@RequestMapping(PAYMENT_PLANS_PATH)
@Tag(name = PAYMENT_PLANS_TAG, description = PAYMENT_PLANS_TAG_DESCRIPTION)
class GetPaymentPlanController(
    private val getPaymentPlan: GetPaymentPlan,
    private val adapter: PaymentPlanAdapter,
) {

    @GetMapping("/{planId}")
    @Operation(
        summary = "Get a payment plan",
        description = "Anyone can read a plan, active or retired: plans are public data, " +
            "so no identity header is needed.",
    )
    @ApiResponse(responseCode = "200", description = "The plan.")
    @ApiResponse(
        responseCode = "400",
        description = "The id in the path is not a number.$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "No plan has that id (`PLAN_NOT_FOUND`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun get(
        @Parameter(description = "The id of the plan.", example = "1")
        @PathVariable planId: Long,
    ): PaymentPlanResponse = adapter.toResponse(getPaymentPlan.get(GetPaymentPlan.Input(planId)).plan)
}
