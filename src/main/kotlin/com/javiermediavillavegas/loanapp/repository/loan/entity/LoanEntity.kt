package com.javiermediavillavegas.loanapp.repository.loan.entity

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate

/** The `loan` table, with its installments. It never leaves the repository. */
@Entity
@Table(name = "loan")
class LoanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @field:Column(name = "user_id", nullable = false)
    var userId: Long = 0

    @field:Column(name = "merchant_id", nullable = false)
    var merchantId: Long = 0

    @field:Column(nullable = false)
    var amount: Long = 0

    @field:Column(name = "start_date", nullable = false)
    lateinit var startDate: LocalDate

    @field:Column(name = "plan_code", nullable = false, length = 40)
    lateinit var planCode: String

    @field:Column(nullable = false, length = 16)
    lateinit var frequency: String

    @field:Column(name = "apr_basis_points", nullable = false)
    var aprBasisPoints: Int = 0

    @field:Column(nullable = false, length = 16)
    lateinit var status: String

    @field:Column(name = "created_at", nullable = false)
    lateinit var createdAt: Instant

    @OneToMany(mappedBy = "loan", cascade = [CascadeType.ALL], orphanRemoval = true)
    @OrderBy("number")
    var installments: MutableList<InstallmentEntity> = mutableListOf()
}
