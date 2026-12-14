package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.PaymentPlanAdapter
import com.javiermediavillavegas.loanapp.controller.dto.CreatePaymentPlanRequest
import com.javiermediavillavegas.loanapp.controller.dto.PaymentPlanResponse
import com.javiermediavillavegas.loanapp.controller.validator.CreatePaymentPlanRequestValidator
import com.javiermediavillavegas.loanapp.domain.services.inports.CreatePaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.inports.GetPaymentPlan
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import java.net.URI
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** The payment plans: the ways a customer can split a purchase. */
@RestController
@RequestMapping(PaymentPlanController.PATH)
@Tag(name = "Payment plans", description = "The ways a customer can split a purchase, managed by operators.")
class PaymentPlanController(
    private val createPaymentPlan: CreatePaymentPlan,
    private val getPaymentPlan: GetPaymentPlan,
    private val createRequestValidator: CreatePaymentPlanRequestValidator,
    private val adapter: PaymentPlanAdapter,
) {

    @PostMapping
    @Operation(
        summary = "Create a payment plan",
        description = "Only an operator can. The plan is created active. " +
            "Its code must be new, also among retired plans.",
    )
    @ApiResponse(responseCode = "201", description = "The plan was created. `Location` points to it.")
    @ApiResponse(
        responseCode = "400",
        description = "A field is missing or has a wrong type, a value breaks a rule (the `errors` list has every " +
            "problem), or the `Requesting-Operator-Id` header is missing or not a number.",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "The caller is not an operator.",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "409",
        description = "Another plan, retired or not, already has that code (`PLAN_CODE_ALREADY_EXISTS`).",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun create(
        @Parameter(description = "The id of the operator who makes the request, set by the gateway.", required = true)
        @RequestHeader("Requesting-Operator-Id") operatorId: Long,
        @RequestBody request: CreatePaymentPlanRequest,
        httpRequest: HttpServletRequest,
    ): ResponseEntity<PaymentPlanResponse> {
        createRequestValidator.validate(request)
        val plan = createPaymentPlan.create(adapter.toCreateInput(operatorId, request)).plan
        val location = URI.create("${httpRequest.contextPath}$PATH/${plan.id}")
        return ResponseEntity.created(location).body(adapter.toResponse(plan))
    }

    @GetMapping("/{planId}")
    @Operation(
        summary = "Get a payment plan",
        description = "Anyone can read a plan, active or retired: plans are public data, " +
            "so no identity header is needed.",
    )
    @ApiResponse(responseCode = "200", description = "The plan.")
    @ApiResponse(
        responseCode = "400",
        description = "The id in the path is not a number.",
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

    companion object {
        const val PATH = "/v1/payment-plans"
        private const val PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON_VALUE
    }
}
