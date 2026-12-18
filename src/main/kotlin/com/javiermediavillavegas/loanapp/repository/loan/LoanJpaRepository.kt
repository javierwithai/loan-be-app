package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.repository.loan.entity.LoanEntity
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

/** Spring Data access to the `loan` and `installment` tables. Used only by [LoanRepository]. */
interface LoanJpaRepository : JpaRepository<LoanEntity, Long> {

    /** The loans of a user, newest first: the last created, and for the same instant the one with the greater id. */
    /** The loan with its installments, or null if no loan has that id. */
    @EntityGraph(attributePaths = ["installments"])
    fun findWithInstallmentsById(id: Long): LoanEntity?

    @EntityGraph(attributePaths = ["installments"])
    fun findByUserIdOrderByCreatedAtDescIdDesc(userId: Long): List<LoanEntity>
}
