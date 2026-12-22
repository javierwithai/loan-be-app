package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.EmailAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.UserAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.model.UserValues

/** Registers a user. Anyone can: it is how a user comes to exist, so nobody is asking yet. */
fun interface RegisterUser {

    /**
     * Registers the user with the default credit limit and the registration date from the clock.
     *
     * @throws ValidationFailedException if the values are not valid
     * @throws UserAlreadyRegisteredException if the id is already registered
     * @throws EmailAlreadyRegisteredException if another user has the email
     */
    fun register(input: Input): Output

    /** @param userId the id to register the user with, or null to have the service assign the next free one */
    data class Input(val userId: Long?, val values: UserValues)

    data class Output(val user: User)
}
