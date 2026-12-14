package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.services.outports.SavePaymentPlan
import java.time.Instant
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
 * Two requests saving the same code at the same time: one wins and the other fails with the domain exception, never
 * with a database error. The test cannot run in a transaction that is rolled back (the two threads must really commit
 * and conflict), so it commits and empties the table afterwards. Database tests run one after another, so nothing
 * else sees those rows.
 */
@DatabaseTest
class PaymentPlanRepositoryConcurrencyTest {

    @Autowired
    private lateinit var repository: PaymentPlanRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @AfterEach
    fun emptyTheTable() {
        jdbc.update("DELETE FROM payment_plan")
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    fun ofTwoRequestsSavingTheSameCodeAtTheSameTimeOneWinsAndTheOtherFailsWithTheDomainException() {
        val barrier = CyclicBarrier(2)
        val executor = Executors.newFixedThreadPool(2)
        val input = SavePaymentPlan.Input(payIn4Values(), Instant.parse("2026-12-14T10:15:30Z"))

        val outcomes = try {
            val attempts = List(2) {
                executor.submit<Throwable?> {
                    barrier.await()
                    runCatching { repository.save(input) }.exceptionOrNull()
                }
            }
            attempts.map { it.get() }
        } finally {
            executor.shutdown()
        }

        assertThat(outcomes.filterNotNull()).hasSize(1).first().isInstanceOf(PaymentPlanCodeAlreadyExistsException::class.java)
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM payment_plan", Long::class.java)).isEqualTo(1)
    }
}
