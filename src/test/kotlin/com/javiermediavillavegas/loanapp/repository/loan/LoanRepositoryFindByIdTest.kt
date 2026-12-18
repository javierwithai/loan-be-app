package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.model.ANAS_NEW_LOAN
import com.javiermediavillavegas.loanapp.domain.model.InstallmentState
import com.javiermediavillavegas.loanapp.domain.model.Loan
import com.javiermediavillavegas.loanapp.domain.model.NewLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveLoan
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of [LoanRepository]: finding a loan by its id. */
@DatabaseTest
class LoanRepositoryFindByIdTest {

    @Autowired
    private lateinit var repository: LoanRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @BeforeEach
    fun usersAndMerchantExist() {
        insertUser(20, "ana@example.com")
        insertUser(30, "eva@example.com")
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

    private fun find(loanId: Long): Loan? = repository.find(FindLoan.Input(loanId)).loan

    @Test
    fun findsNothingWhenThereAreNoLoans() {
        assertThat(find(1)).isNull()
    }

    @Test
    fun findsNothingWhenOnlyOtherLoansExist() {
        val other = save(ANAS_NEW_LOAN)

        assertThat(find(other.id + 1)).isNull()
    }

    @Test
    fun findsTheLoanWithItsInstallmentsAsItWasSaved() {
        val saved = save(ANAS_NEW_LOAN)

        assertThat(find(saved.id)).isEqualTo(saved)
        assertThat(saved).isEqualTo(ANAS_LOAN.copy(id = saved.id))
    }

    @Test
    fun findsTheLoanAmongOthers() {
        save(ANAS_NEW_LOAN)
        val wanted = save(ANAS_NEW_LOAN.copy(userId = 30, amount = 30000))
        save(ANAS_NEW_LOAN)

        assertThat(find(wanted.id)).isEqualTo(wanted)
    }

    @Test
    fun findsTheInstallmentsInTheOrderOfTheSchedule() {
        val saved = save(ANAS_NEW_LOAN)

        assertThat(find(saved.id)!!.installments.map { it.number }).containsExactly(1, 2)
    }

    @Test
    fun findsTheStateOfAnInstallmentThatHasOne() {
        val withStates = ANAS_NEW_LOAN.copy(
            installments = ANAS_NEW_LOAN.installments.mapIndexed { index, installment ->
                installment.copy(state = if (index == 0) InstallmentState.PAID else InstallmentState.NOT_PAID)
            },
        )
        val saved = save(withStates)

        assertThat(find(saved.id)!!.installments.map { it.state })
            .containsExactly(InstallmentState.PAID, InstallmentState.NOT_PAID)
    }
}
