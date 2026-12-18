package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoansByUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveLoan
import com.javiermediavillavegas.loanapp.repository.loan.adapter.LoanEntityAdapter
import org.springframework.stereotype.Repository

/** Stores loans in the database. */
@Repository
class LoanRepository(
    private val jpaRepository: LoanJpaRepository,
    private val adapter: LoanEntityAdapter,
) : SaveLoan, FindLoansByUser {

    override fun save(input: SaveLoan.Input): SaveLoan.Output {
        val saved = jpaRepository.saveAndFlush(adapter.toNewEntity(input.loan))
        return SaveLoan.Output(adapter.toModel(saved))
    }

    // TODO(2026-12-18, Javier) LOAN_APP-9: implemented in Repositories (task 9).
    override fun find(input: FindLoansByUser.Input): FindLoansByUser.Output =
        throw UnsupportedOperationException("Not implemented yet")
}
