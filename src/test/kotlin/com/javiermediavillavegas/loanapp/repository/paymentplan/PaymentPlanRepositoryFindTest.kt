package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of finding one payment plan through [PaymentPlanRepository]. Every test is rolled back. */
@DatabaseTest
class PaymentPlanRepositoryFindTest {

    @Autowired
    private lateinit var repository: PaymentPlanRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @Test
    fun findsAPlanByItsIdWithEveryValue() {
        val id = insertPaymentPlan(jdbc, "PAY_IN_4")

        val plan = repository.find(FindPaymentPlan.Input(id)).plan

        assertThat(plan).isEqualTo(
            PaymentPlan(
                id, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE,
                Instant.parse("2026-12-14T10:15:30Z"),
            )
        )
    }

    @Test
    fun findsARetiredPlanToo() {
        val id = insertPaymentPlan(jdbc, "PAY_IN_4", "RETIRED")

        val plan = repository.find(FindPaymentPlan.Input(id)).plan

        assertThat(plan?.status).isEqualTo(PlanStatus.RETIRED)
    }

    @Test
    fun findsTheAskedPlanAmongSeveral() {
        insertPaymentPlan(jdbc, "PAY_IN_4")
        val wanted = insertPaymentPlan(jdbc, "MONTHS_3")
        insertPaymentPlan(jdbc, "MONTHS_6")

        val plan = repository.find(FindPaymentPlan.Input(wanted)).plan

        assertThat(plan?.code).isEqualTo("MONTHS_3")
    }

    @Test
    fun findsNothingInAnEmptyTable() {
        assertThat(repository.find(FindPaymentPlan.Input(99)).plan).isNull()
    }

    @Test
    fun findsNothingForAnIdThatNoPlanHasWhenThereAreOtherPlans() {
        insertPaymentPlan(jdbc, "PAY_IN_4")

        assertThat(repository.find(FindPaymentPlan.Input(99)).plan).isNull()
    }
}
