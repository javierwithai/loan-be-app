package com.javiermediavillavegas.loanapp.repository.loan.adapter

import com.javiermediavillavegas.loanapp.domain.model.InstallmentState
import com.javiermediavillavegas.loanapp.domain.model.Loan
import com.javiermediavillavegas.loanapp.domain.model.LoanInstallment
import com.javiermediavillavegas.loanapp.domain.model.LoanStatus
import com.javiermediavillavegas.loanapp.domain.model.NewLoan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.repository.loan.entity.InstallmentEntity
import com.javiermediavillavegas.loanapp.repository.loan.entity.LoanEntity
import java.time.temporal.ChronoUnit
import org.springframework.stereotype.Component

/** Turns [LoanEntity] into the domain model and a new loan into an entity, installments included. */
@Component
class LoanEntityAdapter {

    /** @throws IllegalStateException if the entity has no id: it was never saved */
    fun toModel(entity: LoanEntity): Loan =
        Loan(
            id = checkNotNull(entity.id) { "The loan has no id: it was never saved" },
            userId = entity.userId,
            merchantId = entity.merchantId,
            amount = entity.amount,
            startDate = entity.startDate,
            planCode = entity.planCode,
            frequency = PlanFrequency.valueOf(entity.frequency),
            aprBasisPoints = entity.aprBasisPoints,
            status = LoanStatus.valueOf(entity.status),
            installments = entity.installments.map(::toModel),
            createdAt = entity.createdAt,
        )

    /**
     * An entity without an id: the database gives it one when it is saved. The date is cut to whole seconds (not
     * rounded up), as the column keeps them.
     */
    fun toNewEntity(loan: NewLoan): LoanEntity {
        val entity = LoanEntity().apply {
            userId = loan.userId
            merchantId = loan.merchantId
            amount = loan.amount
            startDate = loan.startDate
            planCode = loan.planCode
            frequency = loan.frequency.name
            aprBasisPoints = loan.aprBasisPoints
            status = loan.status.name
            createdAt = loan.createdAt.truncatedTo(ChronoUnit.SECONDS)
        }
        entity.installments = loan.installments.map { toNewEntity(it, entity) }.toMutableList()
        return entity
    }

    private fun toModel(entity: InstallmentEntity) =
        LoanInstallment(
            number = entity.number,
            dueDate = entity.dueDate,
            principal = entity.principal,
            interest = entity.interest,
            state = entity.state?.let(InstallmentState::valueOf),
        )

    private fun toNewEntity(installment: LoanInstallment, loan: LoanEntity) =
        InstallmentEntity().apply {
            this.loan = loan
            number = installment.number
            dueDate = installment.dueDate
            principal = installment.principal
            interest = installment.interest
            state = installment.state?.name
        }
}
