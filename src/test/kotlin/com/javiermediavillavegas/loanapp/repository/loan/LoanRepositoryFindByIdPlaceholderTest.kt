package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoan
import com.javiermediavillavegas.loanapp.repository.loan.adapter.LoanEntityAdapter
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

/** TODO(2026-12-18, Javier) LOAN_APP-9: a loan is found by id in Repositories (task 13); remove this test then. */
class LoanRepositoryFindByIdPlaceholderTest {

    private val repository = LoanRepository(mock(), LoanEntityAdapter())

    @Test
    fun findingALoanByIdIsNotImplementedYet() {
        assertThatThrownBy { repository.find(FindLoan.Input(1)) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
