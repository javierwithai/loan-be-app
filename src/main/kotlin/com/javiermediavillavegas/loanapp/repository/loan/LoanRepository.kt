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

    override fun find(input: FindLoansByUser.Input): FindLoansByUser.Output =
        FindLoansByUser.Output(
            jpaRepository.findByUserIdOrderByCreatedAtDescIdDesc(input.userId).map(adapter::toModel),
        )
}
