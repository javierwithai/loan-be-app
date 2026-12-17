package com.javiermediavillavegas.loanapp.repository.idempotencykey

import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.services.outports.FindIdempotencyKey
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveIdempotencyKey
import com.javiermediavillavegas.loanapp.repository.idempotencykey.entity.IdempotencyKeyEntity
import java.sql.SQLIntegrityConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.DuplicateKeyException
import org.springframework.stereotype.Repository

/** Stores and finds the request keys of the operations that were done. */
@Repository
class IdempotencyKeyRepository(
    private val jpaRepository: IdempotencyKeyJpaRepository,
) : FindIdempotencyKey, SaveIdempotencyKey {

    override fun find(input: FindIdempotencyKey.Input): FindIdempotencyKey.Output =
        FindIdempotencyKey.Output(jpaRepository.existsById(input.key))

    /**
     * The table refuses a key that is already there, also when another request stored it a moment ago, so only one of
     * two requests with the same key goes on. Any other error of the database is returned as it is.
     */
    override fun save(input: SaveIdempotencyKey.Input) {
        try {
            jpaRepository.saveAndFlush(IdempotencyKeyEntity(input.key))
        } catch (exception: DataIntegrityViolationException) {
            throw if (isDuplicateKey(exception)) OperationAlreadyPerformedException() else exception
        }
    }

    /**
     * A duplicate is told by the table (MySQL's error 1062) or, when the same session already holds the key, by
     * Hibernate before it gets to the table (`DuplicateKeyException`).
     */
    private fun isDuplicateKey(exception: DataIntegrityViolationException): Boolean =
        exception is DuplicateKeyException ||
            generateSequence<Throwable>(exception) { it.cause }
                .filterIsInstance<SQLIntegrityConstraintViolationException>()
                .any { it.errorCode == DUPLICATE_KEY }

    private companion object {
        const val DUPLICATE_KEY = 1062
    }
}
