package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.model.User

/** Lists every registered user, newest first. Only an operator can. */
fun interface ListUsers {

    /** @throws ForbiddenException if the requesting user is not an operator */
    fun list(input: Input): Output

    data class Input(val requestingUserId: Long)

    data class Output(val users: List<User>)
}
