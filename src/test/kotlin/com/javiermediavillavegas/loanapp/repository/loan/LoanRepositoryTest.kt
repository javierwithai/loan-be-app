package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.model.ANAS_NEW_LOAN
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveLoan
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of [LoanRepository]: saving a loan with its installments. */
@DatabaseTest
class LoanRepositoryTest {

    @Autowired
    private lateinit var repository: LoanRepository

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

    private fun count(table: String) = jdbc.queryForObject("SELECT COUNT(*) FROM $table", Int::class.java)

    @Test
    fun answersTheLoanAsItWasStoredWithItsIdAndItsInstallments() {
        val saved = repository.save(SaveLoan.Input(ANAS_NEW_LOAN)).loan

        assertThat(saved).isEqualTo(ANAS_LOAN.copy(id = saved.id))
        assertThat(saved.id).isPositive()
    }

    @Test
    fun answersTheCreationDateInWholeSeconds() {
        val saved = repository.save(
            SaveLoan.Input(ANAS_NEW_LOAN.copy(createdAt = Instant.parse("2026-12-18T10:15:30.999Z"))),
        ).loan

        assertThat(saved.createdAt).isEqualTo(Instant.parse("2026-12-18T10:15:30Z"))
    }

    @Test
    fun storesTheLoanAndEachInstallmentInTheirTables() {
        repository.save(SaveLoan.Input(ANAS_NEW_LOAN))

        assertThat(count("loan")).isEqualTo(1)
        assertThat(count("installment")).isEqualTo(2)
    }

    @Test
    fun givesTwoLoansOfTheSameUserTheirOwnIds() {
        val first = repository.save(SaveLoan.Input(ANAS_NEW_LOAN)).loan
        val second = repository.save(SaveLoan.Input(ANAS_NEW_LOAN)).loan

        assertThat(second.id).isNotEqualTo(first.id)
        assertThat(count("installment")).isEqualTo(4)
    }
}
