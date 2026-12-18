package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoansByUser
import com.javiermediavillavegas.loanapp.repository.loan.adapter.LoanEntityAdapter
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

/** TODO(2026-12-18, Javier) LOAN_APP-9: loans are found in Repositories (task 9); remove this test then. */
class LoanRepositoryFindByUserPlaceholderTest {

    private val repository = LoanRepository(mock(), LoanEntityAdapter())

    @Test
    fun findingTheLoansOfAUserIsNotImplementedYet() {
        assertThatThrownBy { repository.find(FindLoansByUser.Input(20)) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
