package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.User

/** Looks for a user by id. */
fun interface FindUser {

    fun find(input: Input): Output

    data class Input(val userId: Long)

    /** The user, or `null` if no user has that id. */
    data class Output(val user: User?)
}
