package com.javiermediavillavegas.loanapp.repository.merchant

import com.javiermediavillavegas.loanapp.domain.services.outports.FindMerchant
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** TODO(2026-12-17, Javier) LOAN_APP-7: merchants are found in Repositories (task 11); remove this test then. */
class MerchantRepositoryFindPlaceholderTest {

    @Test
    fun findingIsNotImplementedYet() {
        assertThatThrownBy { MerchantRepository().find(FindMerchant.Input(5)) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
