package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.User

/** Finds every user. */
fun interface FindUsers {

    fun findAll(input: Input): Output

    /** Nothing to filter by: there is still one input object, as for every port. */
    data object Input

    /** Newest first; of two registered at the same instant, the greater id first. */
    data class Output(val users: List<User>)
}
