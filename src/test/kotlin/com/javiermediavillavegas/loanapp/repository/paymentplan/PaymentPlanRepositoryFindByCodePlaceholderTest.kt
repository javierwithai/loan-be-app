package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlanByCode
import com.javiermediavillavegas.loanapp.repository.paymentplan.adapter.PaymentPlanEntityAdapter
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

/** TODO(2026-12-15, Javier) LOAN_APP-6: the lookup is implemented in Repositories (task 7); remove this test then. */
class PaymentPlanRepositoryFindByCodePlaceholderTest {

    @Test
    fun findingByCodeIsNotImplementedYet() {
        val repository = PaymentPlanRepository(mock<PaymentPlanJpaRepository>(), mock<PaymentPlanEntityAdapter>())

        assertThatThrownBy { repository.find(FindPaymentPlanByCode.Input("PAY_IN_4")) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
