package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.services.outports.MarkPaymentPlanRetired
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
 * Two requests retiring the same plan at the same time: exactly one of them changes it. Like the concurrency test of
 * saving, it commits for real (outside the rolled-back test transaction) and empties the table afterwards.
 */
@DatabaseTest
class PaymentPlanRepositoryRetireConcurrencyTest {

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
    fun ofTwoRequestsRetiringTheSamePlanAtTheSameTimeExactlyOneChangesIt() {
        val id = insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")
        val barrier = CyclicBarrier(2)
        val executor = Executors.newFixedThreadPool(2)

        val answers = try {
            val attempts = List(2) {
                executor.submit<Boolean> {
                    barrier.await()
                    repository.markRetired(MarkPaymentPlanRetired.Input(id)).retired
                }
            }
            attempts.map { it.get() }
        } finally {
            executor.shutdown()
        }

        assertThat(answers).containsExactlyInAnyOrder(true, false)
    }
}
