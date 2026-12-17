package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.services.inports.CheckOperationNotPerformed
import com.javiermediavillavegas.loanapp.domain.services.outports.FindIdempotencyKey
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Checks that the request key of an operation is not one that was used. */
@Service
@Transactional(readOnly = true)
class CheckOperationNotPerformedService(
    private val findIdempotencyKey: FindIdempotencyKey,
) : CheckOperationNotPerformed {

    override fun check(input: CheckOperationNotPerformed.Input) {
        if (findIdempotencyKey.find(FindIdempotencyKey.Input(input.key)).found) {
            throw OperationAlreadyPerformedException()
        }
    }
}
