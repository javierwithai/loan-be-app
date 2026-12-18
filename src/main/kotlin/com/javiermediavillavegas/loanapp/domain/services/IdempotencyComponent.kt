package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.services.inports.CheckOperationNotPerformed
import com.javiermediavillavegas.loanapp.domain.services.inports.MarkOperationPerformed
import com.javiermediavillavegas.loanapp.domain.validators.IdempotencyKeyValidator
import org.springframework.stereotype.Component

/**
 * Everything an operation needs to be done once for each request key, in one place: the rules about the key, the check
 * that it was not used and the mark that it was. An operation calls it in that order, inside its own transaction.
 */
@Component
class IdempotencyComponent(
    private val keyValidator: IdempotencyKeyValidator,
    private val checkOperationNotPerformed: CheckOperationNotPerformed,
    private val markOperationPerformed: MarkOperationPerformed,
) {

    /** The problems of the key, without throwing, so they can be joined with those of the operation's values. */
    fun violations(key: String): List<DomainViolation> = keyValidator.violations(key)

    /** @throws OperationAlreadyPerformedException if an operation was already done with the key */
    fun requireNotPerformed(key: String) {
        checkOperationNotPerformed.check(CheckOperationNotPerformed.Input(key))
    }

    /**
     * Marks the key as used, once the operation is done. It only works inside the operation's transaction.
     *
     * @throws OperationAlreadyPerformedException if another request marked the key first
     */
    fun markPerformed(key: String) {
        markOperationPerformed.mark(MarkOperationPerformed.Input(key))
    }
}
