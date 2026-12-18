package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.model.ANAS_NEW_LOAN
import com.javiermediavillavegas.loanapp.domain.model.InstallmentState
import com.javiermediavillavegas.loanapp.repository.loan.adapter.LoanEntityAdapter
import com.javiermediavillavegas.loanapp.repository.loan.entity.InstallmentEntity
import com.javiermediavillavegas.loanapp.repository.loan.entity.LoanEntity
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [LoanEntityAdapter]: both directions. */
class LoanEntityAdapterTest {

    private val adapter = LoanEntityAdapter()

    /** The entity of [ANAS_LOAN], as the database would give it back. */
    private fun entity(id: Long?): LoanEntity {
        val loan = LoanEntity().apply {
            this.id = id
            userId = ANAS_LOAN.userId
            merchantId = ANAS_LOAN.merchantId
            amount = ANAS_LOAN.amount
            startDate = ANAS_LOAN.startDate
            planCode = ANAS_LOAN.planCode
            frequency = "MONTHLY"
            aprBasisPoints = ANAS_LOAN.aprBasisPoints
            status = "ACTIVE"
            createdAt = ANAS_LOAN.createdAt
        }
        loan.installments = ANAS_LOAN.installments.map { installment ->
            InstallmentEntity().apply {
                this.loan = loan
                number = installment.number
                dueDate = installment.dueDate
                principal = installment.principal
                interest = installment.interest
                state = null
            }
        }.toMutableList()
        return loan
    }

    @Test
    fun turnsAnEntityIntoALoanWithItsInstallmentsInOrder() {
        val loan = adapter.toModel(entity(1))

        assertThat(loan).isEqualTo(ANAS_LOAN)
    }

    @Test
    fun turnsEachStateOfAnInstallmentIntoItsEnum() {
        val entity = entity(1).apply {
            installments[0].state = "PAID"
            installments[1].state = "NOT_PAID"
        }

        val states = adapter.toModel(entity).installments.map { it.state }

        assertThat(states).containsExactly(InstallmentState.PAID, InstallmentState.NOT_PAID)
    }

    @Test
    fun refusesAnEntityThatWasNeverSaved() {
        assertThatThrownBy { adapter.toModel(entity(null)) }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessage("The loan has no id: it was never saved")
    }

    @Test
    fun turnsANewLoanIntoAnEntityWithoutId() {
        val entity = adapter.toNewEntity(ANAS_NEW_LOAN)

        assertThat(entity.id).isNull()
        assertThat(entity).usingRecursiveComparison()
            .ignoringFields("id", "installments")
            .isEqualTo(entity(null))
    }

    @Test
    fun givesEachInstallmentOfTheNewEntityItsLoanAndNoState() {
        val entity = adapter.toNewEntity(ANAS_NEW_LOAN)

        assertThat(entity.installments.map { it.number }).containsExactly(1, 2)
        assertThat(entity.installments).allSatisfy {
            assertThat(it.loan).isSameAs(entity)
            assertThat(it.state).isNull()
        }
        assertThat(entity.installments[0].principal).isEqualTo(9692)
        assertThat(entity.installments[0].interest).isEqualTo(750)
    }

    @Test
    fun turnsTheStateOfAnInstallmentToBeStoredIntoItsName() {
        val installments = ANAS_NEW_LOAN.installments.mapIndexed { index, installment ->
            installment.copy(state = if (index == 0) InstallmentState.PAID else InstallmentState.NOT_PAID)
        }

        val entity = adapter.toNewEntity(ANAS_NEW_LOAN.copy(installments = installments))

        assertThat(entity.installments.map { it.state }).containsExactly("PAID", "NOT_PAID")
    }

    @Test
    fun cutsTheCreationDateToWholeSeconds() {
        val entity = adapter.toNewEntity(ANAS_NEW_LOAN.copy(createdAt = Instant.parse("2026-12-18T10:15:30.999Z")))

        assertThat(entity.createdAt).isEqualTo(Instant.parse("2026-12-18T10:15:30Z"))
    }
}
