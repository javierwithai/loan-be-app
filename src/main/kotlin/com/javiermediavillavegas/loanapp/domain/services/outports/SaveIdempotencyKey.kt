package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException

/** Stores a request key that an operation used. */
fun interface SaveIdempotencyKey {

    /** @throws OperationAlreadyPerformedException if the key is already stored, also when it was stored a moment ago */
    fun save(input: Input)

    data class Input(val key: String)
}
