package com.javiermediavillavegas.loanapp.domain.model

/**
 * The values that define a payment plan, before it has an id, a status or a creation date. Same meaning as the
 * fields of [PaymentPlan].
 */
data class PaymentPlanValues(
    val code: String,
    val name: String,
    val installments: Int,
    val frequency: PlanFrequency,
    val aprBasisPoints: Int,
    val minAmount: Long,
    val maxAmount: Long,
)
