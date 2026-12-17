package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException

/**
 * Marks the request key of an operation as used, once the operation is done. It has to be called from the
 * transaction of the operation: if the key turns out to be taken (by a request that arrived at the same time), the
 * exception undoes the operation too.
 */
fun interface MarkOperationPerformed {

    /** @throws OperationAlreadyPerformedException if the key was already marked */
    fun mark(input: Input)

    data class Input(val key: String)
}
