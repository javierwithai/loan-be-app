package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.services.inports.MarkOperationPerformed
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveIdempotencyKey
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

/**
 * Marks the request key of an operation as used. `MANDATORY`: it joins the transaction of the operation, and refuses to
 * run without one, because a key stored alone would stay even if the operation failed.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
class MarkOperationPerformedService(
    private val saveIdempotencyKey: SaveIdempotencyKey,
) : MarkOperationPerformed {

    override fun mark(input: MarkOperationPerformed.Input) {
        saveIdempotencyKey.save(SaveIdempotencyKey.Input(input.key))
    }
}
