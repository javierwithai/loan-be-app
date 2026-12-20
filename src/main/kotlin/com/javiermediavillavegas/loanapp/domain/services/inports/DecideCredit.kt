package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.CreditDecision
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionValues

/** Decides whether a user can take a loan for an amount. Nothing is saved. Only that user can ask. */
fun interface DecideCredit {

    /**
     * Works out the decision now, from the user's credit limit and loans. A decline is an answer, not an error.
     *
     * @throws ForbiddenException if the requesting user is another one
     * @throws ValidationFailedException if the values are not valid
     * @throws UserNotFoundException if the user is not registered
     */
    fun decide(input: Input): Output

    data class Input(val requestingUserId: Long, val userId: Long, val values: CreditDecisionValues)

    data class Output(val decision: CreditDecision)
}
