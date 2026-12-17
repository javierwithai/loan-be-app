package com.javiermediavillavegas.loanapp.repository.idempotencykey

import com.javiermediavillavegas.loanapp.domain.services.outports.FindIdempotencyKey
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveIdempotencyKey
import org.springframework.stereotype.Repository

/** Stores and finds the request keys of the operations that were done. */
@Repository
class IdempotencyKeyRepository : FindIdempotencyKey, SaveIdempotencyKey {

    // TODO(2026-12-17, Javier) LOAN_APP-8: implemented in Repositories (task 7).
    override fun find(input: FindIdempotencyKey.Input): FindIdempotencyKey.Output =
        throw UnsupportedOperationException("Not implemented yet")

    // TODO(2026-12-17, Javier) LOAN_APP-8: implemented in Repositories (task 7).
    override fun save(input: SaveIdempotencyKey.Input): Unit =
        throw UnsupportedOperationException("Not implemented yet")
}
