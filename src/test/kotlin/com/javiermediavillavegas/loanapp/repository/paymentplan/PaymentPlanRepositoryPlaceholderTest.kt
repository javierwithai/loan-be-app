package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.services.outports.SavePaymentPlan
import java.time.Instant
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Exists only to be removed: the repository's methods are placeholders until the Repositories tasks. */
class PaymentPlanRepositoryPlaceholderTest {

    private val values = PaymentPlanValues("PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000)

    @Test
    fun savingIsNotImplementedYet() {
        assertThatThrownBy {
            PaymentPlanRepository().save(SavePaymentPlan.Input(values, Instant.parse("2026-12-14T10:15:30Z")))
        }.isInstanceOf(UnsupportedOperationException::class.java)
    }
}
