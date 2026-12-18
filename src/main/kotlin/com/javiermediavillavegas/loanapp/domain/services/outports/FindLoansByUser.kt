package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.Loan

/** Looks for the loans of a user. */
fun interface FindLoansByUser {

    fun find(input: Input): Output

    data class Input(val userId: Long)

    /** The loans, newest first (the one created last, and for the same instant the one with the greater id). */
    data class Output(val loans: List<Loan>)
}
