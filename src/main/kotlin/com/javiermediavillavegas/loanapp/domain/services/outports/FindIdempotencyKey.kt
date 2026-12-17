package com.javiermediavillavegas.loanapp.domain.services.outports

/** Looks for a request key that an operation used. */
fun interface FindIdempotencyKey {

    fun find(input: Input): Output

    data class Input(val key: String)

    /** Whether an operation was done with the key. */
    data class Output(val found: Boolean)
}
