package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.repository.paymentplan.adapter.PaymentPlanEntityAdapter
import com.javiermediavillavegas.loanapp.repository.paymentplan.entity.PaymentPlanEntity
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [PaymentPlanEntityAdapter]: both directions. */
class PaymentPlanEntityAdapterTest {

    private val adapter = PaymentPlanEntityAdapter()
    private val createdAt = Instant.parse("2026-12-14T10:15:30Z")

    private fun entity(id: Long?, status: PlanStatus) = PaymentPlanEntity().apply {
        this.id = id
        code = "MONTHS_6"
        name = "6 months"
        installments = 6
        frequency = PlanFrequency.MONTHLY
        aprBasisPoints = 1500
        minAmount = 20000
        maxAmount = 500000
        this.status = status
        createdAt = this@PaymentPlanEntityAdapterTest.createdAt
    }

    @Test
    fun mapsEveryFieldOfAnEntityToThePlan() {
        val plan = adapter.toModel(entity(3, PlanStatus.ACTIVE))

        assertThat(plan).isEqualTo(
            PaymentPlan(3, "MONTHS_6", "6 months", 6, PlanFrequency.MONTHLY, 1500, 20000, 500000, PlanStatus.ACTIVE, createdAt)
        )
    }

    @Test
    fun mapsARetiredEntityToARetiredPlan() {
        val plan = adapter.toModel(entity(3, PlanStatus.RETIRED))

        assertThat(plan.status).isEqualTo(PlanStatus.RETIRED)
    }

    @Test
    fun refusesToMapAnEntityThatWasNeverSaved() {
        assertThatThrownBy { adapter.toModel(entity(null, PlanStatus.ACTIVE)) }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessage("The payment plan has no id: it was never saved")
    }

    @Test
    fun keepsTheCreationDateInWholeSecondsWithoutRoundingUp() {
        val values = PaymentPlanValues("MONTHS_6", "6 months", 6, PlanFrequency.MONTHLY, 1500, 20000, 500000)

        val entity = adapter.toNewEntity(values, Instant.parse("2026-12-14T10:15:30.987654Z"))

        assertThat(entity.createdAt).isEqualTo(Instant.parse("2026-12-14T10:15:30Z"))
    }

    @Test
    fun mapsTheValuesOfANewPlanToAnActiveEntity() {
        val values = PaymentPlanValues("MONTHS_6", "6 months", 6, PlanFrequency.MONTHLY, 1500, 20000, 500000)

        val entity = adapter.toNewEntity(values, createdAt)

        assertThat(entity).usingRecursiveComparison().isEqualTo(entity(null, PlanStatus.ACTIVE))
    }
}
