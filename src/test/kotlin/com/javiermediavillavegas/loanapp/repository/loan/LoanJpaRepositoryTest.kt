package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.repository.loan.entity.InstallmentEntity
import com.javiermediavillavegas.loanapp.repository.loan.entity.LoanEntity
import jakarta.persistence.EntityManager
import java.time.Instant
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate

/**
 * Database test of the `loan` and `installment` tables through [LoanJpaRepository]: the mapping, the foreign keys and
 * the CHECK constraints (written directly, as the domain would never let them through).
 */
@DatabaseTest
class LoanJpaRepositoryTest {

    @Autowired
    private lateinit var repository: LoanJpaRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @BeforeEach
    fun userAndMerchantExist() {
        jdbc.update(
            "INSERT INTO user (id, first_name, last_name, age, email, credit_limit, created_at) " +
                "VALUES (20, 'Ana', 'García', 30, 'ana@example.com', 150000, '2026-12-17 10:15:30')",
        )
        jdbc.update("INSERT INTO merchant (id, name, created_at) VALUES (1, 'Book Store', '2026-12-17 10:15:30')")
    }

    private fun installment(
        loan: LoanEntity,
        number: Int,
        principal: Long = 10000,
        interest: Long = 0,
        state: String? = null,
    ) = InstallmentEntity().apply {
        this.loan = loan
        this.number = number
        dueDate = LocalDate.of(2027, 1, 28).plusMonths(number.toLong())
        this.principal = principal
        this.interest = interest
        this.state = state
    }

    private fun entity(userId: Long = 20, merchantId: Long = 1, amount: Long = 20000): LoanEntity {
        val loan = LoanEntity().apply {
            this.userId = userId
            this.merchantId = merchantId
            this.amount = amount
            startDate = LocalDate.of(2026, 12, 18)
            planCode = "MONTHS_2"
            frequency = "MONTHLY"
            aprBasisPoints = 1500
            status = "ACTIVE"
            createdAt = Instant.parse("2026-12-18T10:15:30Z")
        }
        loan.installments = mutableListOf(installment(loan, 1), installment(loan, 2))
        return loan
    }

    private fun save(entity: LoanEntity): LoanEntity {
        val saved = repository.saveAndFlush(entity)
        entityManager.clear()
        return saved
    }

    private fun withInstallments(vararg numbers: Int, build: (LoanEntity, Int) -> InstallmentEntity) =
        entity().also { loan -> loan.installments = numbers.map { build(loan, it) }.toMutableList() }

    @Test
    fun savesALoanWithItsInstallmentsAndReadsThemBackWithEveryValue() {
        val id = save(entity()).id!!

        val found = repository.findById(id).orElseThrow()

        assertThat(found).usingRecursiveComparison().ignoringFields("id", "installments").isEqualTo(entity())
        assertThat(found.installments.map { it.number }).containsExactly(1, 2)
        assertThat(found.installments[1].dueDate).isEqualTo(LocalDate.of(2027, 3, 28))
        assertThat(found.installments[1].principal).isEqualTo(10000)
    }

    @Test
    fun readsTheInstallmentsInTheOrderOfTheSchedule() {
        val id = save(withInstallments(2, 1) { loan, number -> installment(loan, number) }).id!!

        val numbers = repository.findById(id).orElseThrow().installments.map { it.number }

        assertThat(numbers).containsExactly(1, 2)
    }

    @Test
    fun storesAnInstallmentWithNoStateAsNull() {
        save(entity())

        val states = jdbc.queryForList("SELECT state FROM installment", String::class.java)

        assertThat(states).containsExactly(null, null)
    }

    @Test
    fun storesThePaidAndNotPaidStates() {
        save(withInstallments(1, 2) { loan, number -> installment(loan, number, state = if (number == 1) "PAID" else "NOT_PAID") })

        val states = jdbc.queryForList("SELECT state FROM installment ORDER BY number", String::class.java)

        assertThat(states).containsExactly("PAID", "NOT_PAID")
    }

    @Test
    fun storesTheCreationDateInUtc() {
        save(entity())

        val stored = jdbc.queryForObject(
            "SELECT DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') FROM loan",
            String::class.java,
        )

        assertThat(stored).isEqualTo("2026-12-18 10:15:30")
    }

    @Test
    fun refusesALoanOfAUserWhoDoesNotExist() {
        assertThatThrownBy { repository.saveAndFlush(entity(userId = 99)) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun refusesALoanWithAMerchantWhoDoesNotExist() {
        assertThatThrownBy { repository.saveAndFlush(entity(merchantId = 99)) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun refusesALoanOfNothing() {
        assertThatThrownBy { repository.saveAndFlush(entity(amount = 0)) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun refusesAnInstallmentThatPaysNothingOfThePurchase() {
        val loan = withInstallments(1) { owner, number -> installment(owner, number, principal = 0) }

        assertThatThrownBy { repository.saveAndFlush(loan) }.isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun refusesAnInstallmentWithNegativeInterest() {
        val loan = withInstallments(1) { owner, number -> installment(owner, number, interest = -1) }

        assertThatThrownBy { repository.saveAndFlush(loan) }.isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun acceptsAnInstallmentWithNoInterest() {
        val loan = withInstallments(1) { owner, number -> installment(owner, number, interest = 0) }

        assertThat(repository.saveAndFlush(loan).id).isNotNull()
    }

    @Test
    fun refusesAnInstallmentWithAStateThatDoesNotExist() {
        val loan = withInstallments(1) { owner, number -> installment(owner, number, state = "LATE") }

        assertThatThrownBy { repository.saveAndFlush(loan) }.isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun refusesAnInstallmentNumberBelowOne() {
        val loan = withInstallments(0) { owner, number -> installment(owner, number) }

        assertThatThrownBy { repository.saveAndFlush(loan) }.isInstanceOf(DataIntegrityViolationException::class.java)
    }
}
