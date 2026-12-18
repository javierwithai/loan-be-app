package com.javiermediavillavegas.loanapp.controller.adapter

import com.javiermediavillavegas.loanapp.controller.dto.CreateLoanRequest
import com.javiermediavillavegas.loanapp.controller.dto.LoanInstallmentResponse
import com.javiermediavillavegas.loanapp.controller.dto.PlanFrequencyDto
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.model.InstallmentState
import com.javiermediavillavegas.loanapp.domain.model.LoanValues
import com.javiermediavillavegas.loanapp.domain.services.inports.CreateLoan
import java.math.BigDecimal
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [LoanAdapter]: both directions. */
class LoanAdapterTest {

    private val adapter = LoanAdapter()

    private val request = CreateLoanRequest(merchantId = 1, amount = BigDecimal("10000.00"), plan = "pay_in_4", startDate = null)

    @Test
    fun turnsTheRequestIntoTheInputOfTheUseCaseWithNoStartDate() {
        val input = adapter.toCreateInput(requestingUserId = 20, userId = 20, idempotencyKey = "k-1", request = request)

        assertThat(input).isEqualTo(
            CreateLoan.Input(20, 20, LoanValues(merchantId = 1, amount = 10000, planCode = "pay_in_4", startDate = null), "k-1"),
        )
    }

    @Test
    fun readsTheStartDateOfTheRequest() {
        val input = adapter.toCreateInput(20, 20, "k-1", request.copy(startDate = "2027-01-05"))

        assertThat(input.values.startDate).isEqualTo(LocalDate.of(2027, 1, 5))
    }

    @Test
    fun keepsTheRequestingUserAndTheUserOfThePathApart() {
        val input = adapter.toCreateInput(requestingUserId = 30, userId = 20, idempotencyKey = "k-1", request = request)

        assertThat(input.requestingUserId).isEqualTo(30)
        assertThat(input.userId).isEqualTo(20)
    }

    @Test
    fun turnsALoanIntoItsResponse() {
        val response = adapter.toResponse(ANAS_LOAN)

        assertThat(response.id).isEqualTo(1)
        assertThat(response.userId).isEqualTo(20)
        assertThat(response.merchantId).isEqualTo(1)
        assertThat(response.amount).isEqualTo(20000)
        assertThat(response.startDate).isEqualTo("2026-12-18")
        assertThat(response.plan).isEqualTo("MONTHS_2")
        assertThat(response.frequency).isEqualTo(PlanFrequencyDto.MONTHLY)
        assertThat(response.aprBasisPoints).isEqualTo(1500)
        assertThat(response.status).isEqualTo("ACTIVE")
        assertThat(response.totalInterest).isEqualTo(1379)
        assertThat(response.totalToPay).isEqualTo(20884)
        assertThat(response.createdAt).isEqualTo(ANAS_LOAN.createdAt)
        assertThat(response.installments).containsExactly(
            LoanInstallmentResponse(1, "2027-01-31", 9692, 750, 10442, null),
            LoanInstallmentResponse(2, "2027-02-28", 9813, 629, 10442, null),
        )
    }

    @Test
    fun namesTheStateOfAnInstallmentThatHasOne() {
        val loan = ANAS_LOAN.copy(
            installments = ANAS_LOAN.installments.mapIndexed { index, installment ->
                installment.copy(state = if (index == 0) InstallmentState.PAID else InstallmentState.NOT_PAID)
            },
        )

        assertThat(adapter.toResponse(loan).installments.map { it.state }).containsExactly("PAID", "NOT_PAID")
    }
}
