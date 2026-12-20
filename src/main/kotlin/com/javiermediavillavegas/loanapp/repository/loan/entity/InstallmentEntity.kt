package com.javiermediavillavegas.loanapp.repository.loan.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.LocalDate

/** The `installment` table. It never leaves the repository. */
@Entity
@Table(name = "installment")
@IdClass(InstallmentKey::class)
class InstallmentEntity {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_id", nullable = false)
    lateinit var loan: LoanEntity

    @Id
    @field:Column(nullable = false)
    var number: Int = 0

    @field:Column(name = "due_date", nullable = false)
    lateinit var dueDate: LocalDate

    @field:Column(nullable = false)
    var principal: Long = 0

    @field:Column(nullable = false)
    var interest: Long = 0

    /** `PAID`, `NOT_PAID`, or null when it is not paid yet and not due. */
    @field:Column(length = 16)
    var state: String? = null
}
