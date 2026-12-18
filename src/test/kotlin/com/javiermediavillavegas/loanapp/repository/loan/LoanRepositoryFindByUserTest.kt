package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.model.ANAS_NEW_LOAN
import com.javiermediavillavegas.loanapp.domain.model.InstallmentState
import com.javiermediavillavegas.loanapp.domain.model.Loan
import com.javiermediavillavegas.loanapp.domain.model.NewLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoansByUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveLoan
import jakarta.persistence.EntityManager
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of [LoanRepository]: finding the loans of a user, newest first. */
@DatabaseTest
class LoanRepositoryFindByUserTest {

    @Autowired
    private lateinit var repository: LoanRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private val anaId = 20L
    private val evaId = 30L

    @BeforeEach
    fun usersAndMerchantExist() {
        insertUser(anaId, "ana@example.com")
        insertUser(evaId, "eva@example.com")
        jdbc.update("INSERT INTO merchant (id, name, created_at) VALUES (1, 'Book Store', '2026-12-17 10:15:30')")
    }

    private fun insertUser(id: Long, email: String) = jdbc.update(
        "INSERT INTO user (id, first_name, last_name, age, email, credit_limit, created_at) " +
            "VALUES (?, 'Ana', 'García', 30, ?, 150000, '2026-12-17 10:15:30')",
        id, email,
    )

    /** Each save is a request of its own: nothing of the earlier ones stays in memory. */
    private fun save(loan: NewLoan): Loan {
        val saved = repository.save(SaveLoan.Input(loan)).loan
        entityManager.flush()
        entityManager.clear()
        return saved
    }

    private fun loansOf(userId: Long): List<Loan> = repository.find(FindLoansByUser.Input(userId)).loans

    private fun createdAt(text: String): Instant = Instant.parse(text)

    @Test
    fun findsNothingWhenThereAreNoLoans() {
        assertThat(loansOf(anaId)).isEmpty()
    }

    @Test
    fun findsNothingWhenOnlyOtherUsersHaveLoans() {
        save(ANAS_NEW_LOAN.copy(userId = evaId))

        assertThat(loansOf(anaId)).isEmpty()
    }

    @Test
    fun findsTheLoanOfTheUserWithItsInstallmentsAsItWasSaved() {
        val saved = save(ANAS_NEW_LOAN)

        assertThat(loansOf(anaId)).containsExactly(saved)
        assertThat(saved).isEqualTo(ANAS_LOAN.copy(id = saved.id))
    }

    @Test
    fun findsOnlyTheLoansOfTheUserAmongThoseOfOthers() {
        val anas = save(ANAS_NEW_LOAN)
        save(ANAS_NEW_LOAN.copy(userId = evaId))

        assertThat(loansOf(anaId)).containsExactly(anas)
    }

    @Test
    fun findsTheNewestLoanFirst() {
        val older = save(ANAS_NEW_LOAN.copy(createdAt = createdAt("2026-12-18T10:00:00Z")))
        val newest = save(ANAS_NEW_LOAN.copy(createdAt = createdAt("2026-12-20T10:00:00Z")))
        val middle = save(ANAS_NEW_LOAN.copy(createdAt = createdAt("2026-12-19T10:00:00Z")))

        assertThat(loansOf(anaId)).containsExactly(newest, middle, older)
    }

    @Test
    fun findsTheLoanWithTheGreaterIdFirstWhenTheyWereCreatedAtTheSameInstant() {
        val first = save(ANAS_NEW_LOAN)
        val second = save(ANAS_NEW_LOAN)

        assertThat(loansOf(anaId)).containsExactly(second, first)
    }

    @Test
    fun findsTheInstallmentsOfEachLoanInTheOrderOfTheSchedule() {
        save(ANAS_NEW_LOAN.copy(createdAt = createdAt("2026-12-18T10:00:00Z")))
        save(ANAS_NEW_LOAN.copy(createdAt = createdAt("2026-12-19T10:00:00Z")))

        val numbers = loansOf(anaId).map { loan -> loan.installments.map { it.number } }

        assertThat(numbers).containsExactly(listOf(1, 2), listOf(1, 2))
    }

    @Test
    fun findsTheStateOfAnInstallmentThatHasOne() {
        val withStates = ANAS_NEW_LOAN.copy(
            installments = ANAS_NEW_LOAN.installments.mapIndexed { index, installment ->
                installment.copy(state = if (index == 0) InstallmentState.PAID else InstallmentState.NOT_PAID)
            },
        )
        save(withStates)

        val states = loansOf(anaId).single().installments.map { it.state }

        assertThat(states).containsExactly(InstallmentState.PAID, InstallmentState.NOT_PAID)
    }
}
