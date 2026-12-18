package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.Loan
import com.javiermediavillavegas.loanapp.domain.model.NewLoan

/** Stores a new loan. */
fun interface SaveLoan {

    /** Stores the loan and all its installments, or nothing, and gives the loan its id. */
    fun save(input: Input): Output

    data class Input(val loan: NewLoan)

    data class Output(val loan: Loan)
}
