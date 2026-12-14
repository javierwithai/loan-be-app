package com.javiermediavillavegas.loanapp.controller.adapter

import com.javiermediavillavegas.loanapp.controller.dto.CreatePaymentPlanRequest
import com.javiermediavillavegas.loanapp.controller.dto.PaymentPlanResponse
import com.javiermediavillavegas.loanapp.controller.dto.PlanFrequencyDto
import com.javiermediavillavegas.loanapp.controller.validator.ListPaymentPlansQueryValidator
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.services.inports.CreatePaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.inports.ListPaymentPlans
import com.javiermediavillavegas.loanapp.domain.services.inports.RetirePaymentPlan
import org.springframework.stereotype.Component

/** Turns the controller's DTOs into what the domain uses, and the domain's plans into DTOs. */
@Component
class PaymentPlanAdapter {

    /**
     * The request must have been validated: none of its fields is null, which is why `!!` is safe here (the domain
     * checks the values themselves).
     */
    fun toCreateInput(operatorId: Long, request: CreatePaymentPlanRequest): CreatePaymentPlan.Input =
        CreatePaymentPlan.Input(
            requestingOperatorId = operatorId,
            values = PaymentPlanValues(
                code = request.code!!,
                name = request.name!!,
                installments = request.installments!!,
                frequency = PlanFrequency.valueOf(request.frequency!!.name),
                aprBasisPoints = request.aprBasisPoints!!,
                minAmount = request.minAmount!!,
                maxAmount = request.maxAmount!!,
            ),
        )

    /** The query must have been validated: `status` is null, `ACTIVE` or `ALL`. */
    fun toListInput(operatorId: Long?, status: String?, amount: Long?): ListPaymentPlans.Input =
        ListPaymentPlans.Input(
            requestingOperatorId = operatorId,
            includeRetired = status == ListPaymentPlansQueryValidator.ALL,
            amount = amount,
        )

    fun toRetireInput(operatorId: Long, planId: Long): RetirePaymentPlan.Input =
        RetirePaymentPlan.Input(requestingOperatorId = operatorId, planId = planId)

    fun toResponse(plan: PaymentPlan): PaymentPlanResponse =
        PaymentPlanResponse(
            id = plan.id,
            code = plan.code,
            name = plan.name,
            installments = plan.installments,
            frequency = PlanFrequencyDto.valueOf(plan.frequency.name),
            aprBasisPoints = plan.aprBasisPoints,
            minAmount = plan.minAmount,
            maxAmount = plan.maxAmount,
            status = plan.status.name,
            createdAt = plan.createdAt,
        )
}
