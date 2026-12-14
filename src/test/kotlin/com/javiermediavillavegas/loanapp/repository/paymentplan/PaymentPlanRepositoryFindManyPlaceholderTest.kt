package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlans
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

/** Exists only to be removed: the repository's methods are placeholders until the Repositories tasks. */
class PaymentPlanRepositoryFindManyPlaceholderTest {

    @Test
    fun findingManyIsNotImplementedYet() {
        assertThatThrownBy { PaymentPlanRepository(mock(), mock()).find(FindPaymentPlans.Input(setOf(PlanStatus.ACTIVE))) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
