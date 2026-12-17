package com.javiermediavillavegas.loanapp.repository.idempotencykey

import com.javiermediavillavegas.loanapp.domain.services.outports.FindIdempotencyKey
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** TODO(2026-12-17, Javier) LOAN_APP-8: request keys are stored in Repositories (task 7); remove this test then. */
class IdempotencyKeyRepositoryPlaceholderTest {

    @Test
    fun findingIsNotImplementedYet() {
        assertThatThrownBy { IdempotencyKeyRepository().find(FindIdempotencyKey.Input("order-1")) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
