package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.model.Loan

/** Lists the loans of a user. Only that user can. */
fun interface ListLoans {

    /**
     * All the loans of the user, newest first. Empty when there are none.
     *
     * @throws ForbiddenException if the requesting user is another one
     */
    fun list(input: Input): Output

    data class Input(val requestingUserId: Long, val userId: Long)

    data class Output(val loans: List<Loan>)
}
