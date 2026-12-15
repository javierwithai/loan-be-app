package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.repository.paymentplan.entity.PaymentPlanEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional

/** Spring Data access to the `payment_plan` table. Used only by [PaymentPlanRepository]. */
interface PaymentPlanJpaRepository : JpaRepository<PaymentPlanEntity, Long> {

    /** The plans that have one of the [statuses], ordered by code. */
    fun findByStatusInOrderByCodeAsc(statuses: Collection<PlanStatus>): List<PaymentPlanEntity>

    /** The plan with that [code] (the column does not tell upper from lower case), or null if no plan has it. */
    fun findByCode(code: String): PaymentPlanEntity?

    /**
     * Retires the plan, but only if it is still active, and answers how many rows changed: 1, or 0 if the plan does not
     * exist or was already retired (also by another request an instant ago: the check and the change are one
     * statement).
     */
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
        "update PaymentPlanEntity p set p.status = $RETIRED where p.id = :id and p.status = $ACTIVE"
    )
    fun retireIfActive(@Param("id") id: Long): Int
}

private const val PLAN_STATUS = "com.javiermediavillavegas.loanapp.domain.model.PlanStatus"
private const val ACTIVE = "$PLAN_STATUS.ACTIVE"
private const val RETIRED = "$PLAN_STATUS.RETIRED"
