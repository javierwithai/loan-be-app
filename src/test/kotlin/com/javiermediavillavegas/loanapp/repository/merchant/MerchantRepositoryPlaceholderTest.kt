package com.javiermediavillavegas.loanapp.repository.merchant

import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveMerchant
import java.time.Instant
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** TODO(2026-12-17, Javier) LOAN_APP-7: merchants are stored in Repositories (task 11); remove this test then. */
class MerchantRepositoryPlaceholderTest {

    @Test
    fun savingIsNotImplementedYet() {
        val input = SaveMerchant.Input(MerchantValues("Book Store"), Instant.parse("2026-12-17T10:15:30Z"))

        assertThatThrownBy { MerchantRepository().save(input) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
