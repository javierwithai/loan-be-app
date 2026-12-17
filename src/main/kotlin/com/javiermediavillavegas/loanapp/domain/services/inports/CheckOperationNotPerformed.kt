package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException

/**
 * Checks that the request key of an operation was not used by one that was done. The operation's service calls it
 * after validating and before doing anything, so a retry stops before it changes anything.
 */
fun interface CheckOperationNotPerformed {

    /** @throws OperationAlreadyPerformedException if an operation was already done with the key */
    fun check(input: Input)

    data class Input(val key: String)
}
