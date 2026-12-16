package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.User

/** Reads a user's data. Only that user can. */
fun interface GetUser {

    /**
     * @throws ForbiddenException if the requesting user is another one, whether the user exists or not
     * @throws UserNotFoundException if the requesting user is not registered
     */
    fun get(input: Input): Output

    data class Input(val requestingUserId: Long, val userId: Long)

    data class Output(val user: User)
}
