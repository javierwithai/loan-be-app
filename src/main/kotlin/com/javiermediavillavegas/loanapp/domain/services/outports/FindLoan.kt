package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.Loan

/** Looks for a loan by id. */
fun interface FindLoan {

    fun find(input: Input): Output

    data class Input(val loanId: Long)

    /** The loan, or `null` if no loan has that id. */
    data class Output(val loan: Loan?)
}
