package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** TODO(2026-12-17, Javier) LOAN_APP-7: users are found in Repositories (task 10); remove this test then. */
class UserRepositoryFindPlaceholderTest {

    @Test
    fun findingIsNotImplementedYet() {
        assertThatThrownBy { UserRepository().find(FindUser.Input(20)) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
