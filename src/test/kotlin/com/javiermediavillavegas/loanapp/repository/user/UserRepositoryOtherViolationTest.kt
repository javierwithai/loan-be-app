package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.domain.model.NewUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveUser
import com.javiermediavillavegas.loanapp.repository.user.adapter.UserEntityAdapter
import com.javiermediavillavegas.loanapp.repository.user.entity.UserEntity
import java.sql.SQLIntegrityConstraintViolationException
import java.time.Instant
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.dao.DataIntegrityViolationException

/** Unit test (no Spring): a constraint the database reports that is not a duplicate key is not taken for one. */
class UserRepositoryOtherViolationTest {

    private val jpaRepository = mock<UserJpaRepository>()
    private val repository = UserRepository(jpaRepository, UserEntityAdapter())

    @Test
    fun doesNotTakeAMissingValueForADuplicateWhenTheIdIsAssigned() {
        val cause = SQLIntegrityConstraintViolationException("Column 'age' cannot be null", "23000", 1048)
        val failure = DataIntegrityViolationException("Refused", cause)
        whenever(jpaRepository.insertWithoutId(any(), any(), any(), any(), any(), any())).doThrow(failure)
        val user = NewUser(null, "Ana", "García", 30, "ana@example.com", 150_000, Instant.parse("2026-12-17T10:15:30Z"))

        assertThatThrownBy { repository.save(SaveUser.Input(user)) }.isSameAs(failure)
    }

    @Test
    fun doesNotTakeAMissingValueForADuplicate() {
        val cause = SQLIntegrityConstraintViolationException("Column 'age' cannot be null", "23000", 1048)
        val failure = DataIntegrityViolationException("Refused", cause)
        whenever(jpaRepository.saveAndFlush(any<UserEntity>())).doThrow(failure)
        val user = NewUser(20, "Ana", "García", 30, "ana@example.com", 150_000, Instant.parse("2026-12-17T10:15:30Z"))

        assertThatThrownBy { repository.save(SaveUser.Input(user)) }.isSameAs(failure)
    }
}
