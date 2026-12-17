package com.javiermediavillavegas.loanapp.repository.idempotencykey

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveIdempotencyKey
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

/**
 * Two requests saving the same key at the same time: one wins and the other fails with the domain exception, never
 * with a database error. The test cannot run in a transaction that is rolled back (the two threads must really commit
 * and conflict), so it commits and empties the table afterwards. Database tests run one after another, so nothing
 * else sees those rows.
 */
@DatabaseTest
class IdempotencyKeyRepositoryConcurrencyTest {

    @Autowired
    private lateinit var repository: IdempotencyKeyRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @AfterEach
    fun emptyTheTable() {
        jdbc.update("DELETE FROM idempotency_key")
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    fun ofTwoRequestsSavingTheSameKeyAtTheSameTimeOneWinsAndTheOtherFailsWithTheDomainException() {
        val barrier = CyclicBarrier(2)
        val executor = Executors.newFixedThreadPool(2)

        val outcomes = try {
            val attempts = List(2) {
                executor.submit<Throwable?> {
                    barrier.await()
                    runCatching { repository.save(SaveIdempotencyKey.Input("order-1")) }.exceptionOrNull()
                }
            }
            attempts.map { it.get() }
        } finally {
            executor.shutdown()
        }

        assertThat(outcomes.filterNotNull()).hasSize(1).first().isInstanceOf(OperationAlreadyPerformedException::class.java)
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM idempotency_key", Long::class.java)).isEqualTo(1)
    }
}
