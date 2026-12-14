package com.javiermediavillavegas.loanapp.repository.paymentplan.entity

import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/**
 * The `payment_plan` table. It never leaves the repository: the adapter turns it into the domain model. A normal class
 * with mutable properties, as JPA needs; the no-arg constructor is added by the compiler's "jpa" plugin.
 */
@Entity
@Table(name = "payment_plan")
class PaymentPlanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @field:Column(nullable = false, length = 40)
    lateinit var code: String

    @field:Column(nullable = false, length = 100)
    lateinit var name: String

    @field:Column(nullable = false)
    var installments: Int = 0

    @field:Column(nullable = false, length = 16)
    @field:Enumerated(EnumType.STRING)
    lateinit var frequency: PlanFrequency

    @field:Column(name = "apr_basis_points", nullable = false)
    var aprBasisPoints: Int = 0

    @field:Column(name = "min_amount", nullable = false)
    var minAmount: Long = 0

    @field:Column(name = "max_amount", nullable = false)
    var maxAmount: Long = 0

    @field:Column(nullable = false, length = 16)
    @field:Enumerated(EnumType.STRING)
    lateinit var status: PlanStatus

    @field:Column(name = "created_at", nullable = false)
    lateinit var createdAt: Instant
}
