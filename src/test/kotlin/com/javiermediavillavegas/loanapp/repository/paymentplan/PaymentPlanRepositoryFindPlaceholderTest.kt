package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Exists only to be removed: the repository's methods are placeholders until the Repositories tasks. */
class PaymentPlanRepositoryFindPlaceholderTest {

    @Test
    fun findingIsNotImplementedYet() {
        assertThatThrownBy { PaymentPlanRepository().find(FindPaymentPlan.Input(1)) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
