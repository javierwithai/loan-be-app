package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.domain.services.outports.SaveLoan
import org.springframework.stereotype.Repository

/** Stores loans. */
@Repository
class LoanRepository : SaveLoan {

    // TODO(2026-12-18, Javier) LOAN_APP-9: implemented in Repositories (task 9).
    override fun save(input: SaveLoan.Input): SaveLoan.Output =
        throw UnsupportedOperationException("Not implemented yet")
}
