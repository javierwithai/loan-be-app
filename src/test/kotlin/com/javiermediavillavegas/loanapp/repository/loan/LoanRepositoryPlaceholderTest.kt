package com.javiermediavillavegas.loanapp.repository.loan

import com.javiermediavillavegas.loanapp.domain.model.ANAS_NEW_LOAN
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveLoan
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** TODO(2026-12-18, Javier) LOAN_APP-9: loans are stored in Repositories (task 9); remove this test then. */
class LoanRepositoryPlaceholderTest {

    private val repository = LoanRepository()

    @Test
    fun savingIsNotImplementedYet() {
        assertThatThrownBy { repository.save(SaveLoan.Input(ANAS_NEW_LOAN)) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
