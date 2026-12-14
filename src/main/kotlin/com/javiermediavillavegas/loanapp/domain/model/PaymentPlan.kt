package com.javiermediavillavegas.loanapp.domain.model

import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import java.time.Instant

/**
 * A way to split a purchase: how many installments, how often, and at what interest. Its values are never edited:
 * the only change allowed is to retire it.
 *
 * @param aprBasisPoints annual interest rate in basis points: 1500 is 15.00%, and 0 means no interest
 * @param minAmount the smallest purchase the plan accepts, in cents
 * @param maxAmount the largest purchase the plan accepts, in cents
 */
data class PaymentPlan(
    val id: Long,
    val code: String,
    val name: String,
    val installments: Int,
    val frequency: PlanFrequency,
    val aprBasisPoints: Int,
    val minAmount: Long,
    val maxAmount: Long,
    val status: PlanStatus,
    val createdAt: Instant,
) {

    /** The same plan, retired. Throws [PaymentPlanAlreadyRetiredException] if it already is. */
    fun retire(): PaymentPlan {
        if (status == PlanStatus.RETIRED) {
            throw PaymentPlanAlreadyRetiredException(id)
        }
        return copy(status = PlanStatus.RETIRED)
    }

    /** Whether a purchase of [amount] cents is within the plan's limits, both included. */
    fun accepts(amount: Long): Boolean = amount in minAmount..maxAmount
}
