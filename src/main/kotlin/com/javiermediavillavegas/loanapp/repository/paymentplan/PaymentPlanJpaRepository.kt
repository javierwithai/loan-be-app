package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.repository.paymentplan.entity.PaymentPlanEntity
import org.springframework.data.jpa.repository.JpaRepository

/** Spring Data access to the `payment_plan` table. Used only by [PaymentPlanRepository]. */
interface PaymentPlanJpaRepository : JpaRepository<PaymentPlanEntity, Long> {

    /** The plans that have one of the [statuses], ordered by code. */
    fun findByStatusInOrderByCodeAsc(statuses: Collection<PlanStatus>): List<PaymentPlanEntity>
}
