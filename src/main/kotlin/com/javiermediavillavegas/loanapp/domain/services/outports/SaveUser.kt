package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.exception.EmailAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.UserAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.model.NewUser
import com.javiermediavillavegas.loanapp.domain.model.User

/** Stores a new user, and gives it an id if it has none. It never changes one that exists. */
fun interface SaveUser {

    /**
     * @throws UserAlreadyRegisteredException if a user with that id exists
     * @throws EmailAlreadyRegisteredException if another user has the email, whatever its capitals
     */
    fun save(input: Input): Output

    data class Input(val user: NewUser)

    /** The user as it was stored, with its id. */
    data class Output(val user: User)
}
