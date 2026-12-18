package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.LoanNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.Loan

/** Reads a loan of a user. Only that user can. */
fun interface GetLoan {

    /**
     * @throws ForbiddenException if the requesting user is not the user of the loan
     * @throws LoanNotFoundException if no loan has that id, or it belongs to another user
     */
    fun get(input: Input): Output

    data class Input(val requestingUserId: Long, val userId: Long, val loanId: Long)

    data class Output(val loan: Loan)
}
