package com.javiermediavillavegas.loanapp.repository.paymentplan.adapter

import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.repository.paymentplan.entity.PaymentPlanEntity
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.springframework.stereotype.Component

/** Turns [PaymentPlanEntity] into the domain model and the values of a new plan into an entity. */
@Component
class PaymentPlanEntityAdapter {

    /** @throws IllegalStateException if the entity has no id: it was never saved */
    fun toModel(entity: PaymentPlanEntity): PaymentPlan =
        PaymentPlan(
            id = checkNotNull(entity.id) { "The payment plan has no id: it was never saved" },
            code = entity.code,
            name = entity.name,
            installments = entity.installments,
            frequency = entity.frequency,
            aprBasisPoints = entity.aprBasisPoints,
            minAmount = entity.minAmount,
            maxAmount = entity.maxAmount,
            status = entity.status,
            createdAt = entity.createdAt,
        )

    /**
     * An active entity without an id: the database gives it one when it is saved. The creation date is cut to whole
     * seconds (not rounded up), as the column keeps them, so what is saved is what is read back.
     */
    fun toNewEntity(values: PaymentPlanValues, createdAt: Instant): PaymentPlanEntity =
        PaymentPlanEntity().apply {
            code = values.code
            name = values.name
            installments = values.installments
            frequency = values.frequency
            aprBasisPoints = values.aprBasisPoints
            minAmount = values.minAmount
            maxAmount = values.maxAmount
            status = PlanStatus.ACTIVE
            this.createdAt = createdAt.truncatedTo(ChronoUnit.SECONDS)
        }
}
