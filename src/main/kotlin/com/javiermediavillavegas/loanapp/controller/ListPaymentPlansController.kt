package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.PaymentPlanAdapter
import com.javiermediavillavegas.loanapp.controller.dto.PaymentPlanResponse
import com.javiermediavillavegas.loanapp.controller.validator.ListPaymentPlansQueryValidator
import com.javiermediavillavegas.loanapp.domain.services.inports.ListPaymentPlans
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
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/** Lists payment plans. */
@RestController
@RequestMapping(PAYMENT_PLANS_PATH)
@Tag(name = PAYMENT_PLANS_TAG, description = PAYMENT_PLANS_TAG_DESCRIPTION)
class ListPaymentPlansController(
    private val listPaymentPlans: ListPaymentPlans,
    private val queryValidator: ListPaymentPlansQueryValidator,
    private val adapter: PaymentPlanAdapter,
) {

    @GetMapping
    @Operation(
        summary = "List the payment plans",
        description = "The active plans, ordered by code: anyone can ask. With `status=ALL` the retired ones too, " +
            "which only an operator can ask. With `amount`, only the plans that accept that purchase.",
    )
    @ApiResponse(responseCode = "200", description = "The plans, possibly none.")
    @ApiResponse(
        responseCode = "400",
        description = "`status` is not `ACTIVE` or `ALL`, `amount` is not a number or not greater than 0, or " +
            "`status=ALL` comes without the `Requesting-User-Id` header (or it is not a number).$ERRORS_DESCRIPTION",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "`status=ALL` was asked by a caller who is not an operator.",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(implementation = ProblemDetail::class))],
    )
    fun list(
        @Parameter(
            description = "The user who asks, set by the gateway. " +
                "Only needed with `status=ALL`, and then it must be an operator.",
        )
        @RequestHeader("Requesting-User-Id", required = false) userId: Long?,
        @Parameter(
            description = "A purchase amount in cents: only the plans that accept it are listed.",
            example = "15000",
        )
        @RequestParam(required = false) amount: Long?,
        @Parameter(description = "`ACTIVE` (the default) or `ALL`, to include the retired plans.", example = "ALL")
        @RequestParam(required = false) status: String?,
    ): List<PaymentPlanResponse> {
        queryValidator.validate(status, userId)
        return listPaymentPlans.list(adapter.toListInput(userId, status, amount)).plans.map(adapter::toResponse)
    }
}
