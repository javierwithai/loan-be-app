package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.repository.loan.entity.LoanEntity
import org.springframework.data.jpa.repository.JpaRepository

/** Spring Data access to the `loan` and `installment` tables. Used only by [LoanRepository]. */
interface LoanJpaRepository : JpaRepository<LoanEntity, Long>
