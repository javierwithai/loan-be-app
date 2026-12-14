package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.repository.paymentplan.entity.PaymentPlanEntity
import jakarta.persistence.EntityManager
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataAccessException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate

/**
 * Database test of the `payment_plan` table through [PaymentPlanJpaRepository]: the mapping, the unique code (capitals or not), the CHECK
 * constraints (written directly, as the domain would never let them through) and the order by code. Every test is
 * rolled back ([DatabaseTest]).
 */
@DatabaseTest
class PaymentPlanJpaRepositoryTest {

    @Autowired
    private lateinit var repository: PaymentPlanJpaRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private val createdAt = Instant.parse("2026-12-14T10:15:30Z")

    private fun entity(code: String = "PAY_IN_4", status: PlanStatus = PlanStatus.ACTIVE) = PaymentPlanEntity().apply {
        this.code = code
        name = "Pay in 4"
        installments = 4
        frequency = PlanFrequency.BIWEEKLY
        aprBasisPoints = 0
        minAmount = 5000
        maxAmount = 100000
        this.status = status
        createdAt = this@PaymentPlanJpaRepositoryTest.createdAt
    }

    /** Inserts a row without going through JPA, so the table's own constraints are the only protection. */
    private fun insertDirectly(
        code: String = "PAY_IN_4",
        installments: Int = 4,
        frequency: String = "BIWEEKLY",
        aprBasisPoints: Int = 0,
        minAmount: Long = 5000,
        maxAmount: Long = 100000,
        status: String = "ACTIVE",
    ) = jdbc.update(
        "INSERT INTO payment_plan (code, name, installments, frequency, apr_basis_points, min_amount, max_amount, " +
            "status, created_at) VALUES (?, 'Pay in 4', ?, ?, ?, ?, ?, ?, '2026-12-14 10:15:30')",
        code, installments, frequency, aprBasisPoints, minAmount, maxAmount, status,
    )

    // mapping

    @Test
    fun savesAPlanAndReadsItBackWithEveryValue() {
        val saved = repository.saveAndFlush(entity())
        entityManager.clear()

        val found = repository.findById(saved.id!!).orElseThrow()

        assertThat(found).isNotSameAs(saved)
        assertThat(found).usingRecursiveComparison().isEqualTo(saved)
        assertThat(found.createdAt).isEqualTo(createdAt)
    }

    @Test
    fun givesEveryPlanItsOwnId() {
        val first = repository.saveAndFlush(entity("PAY_IN_4"))
        val second = repository.saveAndFlush(entity("MONTHS_3"))

        assertThat(first.id).isNotNull().isNotEqualTo(second.id)
    }

    @Test
    fun storesTheCreationDateInUtc() {
        val saved = repository.saveAndFlush(entity())

        val stored = jdbc.queryForObject(
            "SELECT DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') FROM payment_plan WHERE id = ?",
            String::class.java,
            saved.id,
        )

        assertThat(stored).isEqualTo("2026-12-14 10:15:30")
    }

    // unique code

    @Test
    fun rejectsASecondPlanWithTheSameCode() {
        repository.saveAndFlush(entity("PAY_IN_4"))

        assertThatThrownBy { repository.saveAndFlush(entity("PAY_IN_4")) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun rejectsTheCodeOfARetiredPlanToo() {
        repository.saveAndFlush(entity("PAY_IN_4", PlanStatus.RETIRED))

        assertThatThrownBy { repository.saveAndFlush(entity("PAY_IN_4", PlanStatus.ACTIVE)) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun rejectsTheSameCodeInLowercase() {
        repository.saveAndFlush(entity("PAY_IN_4"))

        assertThatThrownBy { repository.saveAndFlush(entity("pay_in_4")) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
    }

    // CHECK constraints

    @Test
    fun acceptsARowThatKeepsEveryConstraint() {
        assertThatCode { insertDirectly() }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsZeroInstallments() {
        assertThatThrownBy { insertDirectly(installments = 0) }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_payment_plan_installments")
    }

    @Test
    fun rejectsSixtyOneInstallments() {
        assertThatThrownBy { insertDirectly(installments = 61) }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_payment_plan_installments")
    }

    @Test
    fun rejectsANegativeRate() {
        assertThatThrownBy { insertDirectly(aprBasisPoints = -1) }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_payment_plan_apr")
    }

    @Test
    fun rejectsARateAbove3600() {
        assertThatThrownBy { insertDirectly(aprBasisPoints = 3601) }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_payment_plan_apr")
    }

    @Test
    fun rejectsAMinimumAmountOfZero() {
        assertThatThrownBy { insertDirectly(minAmount = 0, maxAmount = 100) }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_payment_plan_amounts")
    }

    @Test
    fun rejectsAMaximumAmountEqualToTheMinimum() {
        assertThatThrownBy { insertDirectly(minAmount = 5000, maxAmount = 5000) }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_payment_plan_amounts")
    }

    @Test
    fun rejectsAnUnknownFrequency() {
        assertThatThrownBy { insertDirectly(frequency = "WEEKLY") }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_payment_plan_frequency")
    }

    @Test
    fun rejectsAnUnknownStatus() {
        assertThatThrownBy { insertDirectly(status = "DELETED") }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_payment_plan_status")
    }

    // find by status, ordered by code

    @Test
    fun findsNothingInAnEmptyTable() {
        assertThat(repository.findByStatusInOrderByCodeAsc(setOf(PlanStatus.ACTIVE))).isEmpty()
    }

    @Test
    fun findsASingleActivePlan() {
        val saved = repository.saveAndFlush(entity("PAY_IN_4"))

        val found = repository.findByStatusInOrderByCodeAsc(setOf(PlanStatus.ACTIVE))

        assertThat(found).extracting<Long?> { it.id }.containsExactly(saved.id)
    }

    @Test
    fun findsOnlyThePlansWithTheAskedStatus() {
        repository.saveAndFlush(entity("PAY_IN_4", PlanStatus.ACTIVE))
        repository.saveAndFlush(entity("MONTHS_3", PlanStatus.RETIRED))

        val found = repository.findByStatusInOrderByCodeAsc(setOf(PlanStatus.ACTIVE))

        assertThat(found).extracting<String> { it.code }.containsExactly("PAY_IN_4")
    }

    @Test
    fun findsThePlansOfBothStatusesWhenAskedForBoth() {
        repository.saveAndFlush(entity("PAY_IN_4", PlanStatus.ACTIVE))
        repository.saveAndFlush(entity("MONTHS_3", PlanStatus.RETIRED))

        val found = repository.findByStatusInOrderByCodeAsc(setOf(PlanStatus.ACTIVE, PlanStatus.RETIRED))

        assertThat(found).extracting<String> { it.code }.containsExactly("MONTHS_3", "PAY_IN_4")
    }

    @Test
    fun ordersThePlansByCodeNotByTheOrderTheyWereSaved() {
        repository.saveAndFlush(entity("PAY_IN_4"))
        repository.saveAndFlush(entity("MONTHS_3"))
        repository.saveAndFlush(entity("MONTHS_12"))

        val found = repository.findByStatusInOrderByCodeAsc(setOf(PlanStatus.ACTIVE))

        assertThat(found).extracting<String> { it.code }.containsExactly("MONTHS_12", "MONTHS_3", "PAY_IN_4")
    }
}
