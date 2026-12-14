package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.services.outports.MarkPaymentPlanRetired
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Exists only to be removed: the repository's methods are placeholders until the Repositories tasks. */
class PaymentPlanRepositoryMarkRetiredPlaceholderTest {

    @Test
    fun markingRetiredIsNotImplementedYet() {
        assertThatThrownBy { PaymentPlanRepository().markRetired(MarkPaymentPlanRetired.Input(1)) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
