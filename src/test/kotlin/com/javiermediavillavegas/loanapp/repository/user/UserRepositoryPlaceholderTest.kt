package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveUser
import java.time.Instant
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** TODO(2026-12-17, Javier) LOAN_APP-7: users are stored in Repositories (task 10); remove this test then. */
class UserRepositoryPlaceholderTest {

    private val repository = UserRepository()

    @Test
    fun savingIsNotImplementedYet() {
        val user = User(20, "Ana", "García", 30, "ana@example.com", 150_000, Instant.parse("2026-12-17T10:15:30Z"))

        assertThatThrownBy { repository.save(SaveUser.Input(user)) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
