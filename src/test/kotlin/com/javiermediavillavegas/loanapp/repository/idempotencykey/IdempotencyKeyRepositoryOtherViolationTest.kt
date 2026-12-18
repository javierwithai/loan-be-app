package com.javiermediavillavegas.loanapp.repository.idempotencykey

import com.javiermediavillavegas.loanapp.domain.services.outports.SaveIdempotencyKey
import com.javiermediavillavegas.loanapp.repository.idempotencykey.entity.IdempotencyKeyEntity
import java.sql.SQLIntegrityConstraintViolationException
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.dao.DataIntegrityViolationException

/** Unit test (no Spring): a constraint the database reports that is not a duplicate key is not taken for one. */
class IdempotencyKeyRepositoryOtherViolationTest {

    private val jpaRepository = mock<IdempotencyKeyJpaRepository>()
    private val repository = IdempotencyKeyRepository(jpaRepository)

    @Test
    fun doesNotTakeAMissingValueForADuplicate() {
        val cause = SQLIntegrityConstraintViolationException("Column 'key_value' cannot be null", "23000", 1048)
        val failure = DataIntegrityViolationException("Refused", cause)
        whenever(jpaRepository.saveAndFlush(any<IdempotencyKeyEntity>())).doThrow(failure)

        assertThatThrownBy { repository.save(SaveIdempotencyKey.Input("order-1")) }.isSameAs(failure)
    }
}
