package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.domain.services.outports.FindUsers
import com.javiermediavillavegas.loanapp.repository.user.adapter.UserEntityAdapter
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

/** Placeholder of LOAN_APP-13, task 1: this test exists only to be removed in task 2. */
class UserRepositoryFindAllPlaceholderTest {

    private val repository = UserRepository(mock(), UserEntityAdapter())

    @Test
    fun findingAllTheUsersIsNotImplementedYet() {
        assertThatThrownBy { repository.findAll(FindUsers.Input) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
