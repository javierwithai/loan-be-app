package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlans
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of finding payment plans by status through [PaymentPlanRepository]. Every test is rolled back. */
@DatabaseTest
class PaymentPlanRepositoryFindManyTest {

    @Autowired
    private lateinit var repository: PaymentPlanRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private val active = setOf(PlanStatus.ACTIVE)
    private val retired = setOf(PlanStatus.RETIRED)
    private val both = setOf(PlanStatus.ACTIVE, PlanStatus.RETIRED)

    private fun codesFound(statuses: Set<PlanStatus>): List<String> =
        repository.find(FindPaymentPlans.Input(statuses)).plans.map { it.code }

    @Test
    fun findsNothingInAnEmptyTable() {
        assertThat(codesFound(both)).isEmpty()
    }

    @Test
    fun findsASingleActivePlanWithEveryValue() {
        val id = insertPaymentPlan(jdbc, "PAY_IN_4")

        val plans = repository.find(FindPaymentPlans.Input(active)).plans

        assertThat(plans).containsExactly(
            PaymentPlan(
                id, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE,
                Instant.parse("2026-12-14T10:15:30Z"),
            )
        )
    }

    @Test
    fun findsOnlyTheActivePlansWhenAskedForThem() {
        insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")
        insertPaymentPlan(jdbc, "MONTHS_3", "RETIRED")

        assertThat(codesFound(active)).containsExactly("PAY_IN_4")
    }

    @Test
    fun findsOnlyTheRetiredPlansWhenAskedForThem() {
        insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")
        insertPaymentPlan(jdbc, "MONTHS_3", "RETIRED")

        assertThat(codesFound(retired)).containsExactly("MONTHS_3")
    }

    @Test
    fun findsThePlansOfBothStatusesWhenAskedForBoth() {
        insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")
        insertPaymentPlan(jdbc, "MONTHS_3", "RETIRED")

        assertThat(codesFound(both)).containsExactly("MONTHS_3", "PAY_IN_4")
    }

    @Test
    fun findsNothingWhenAskedForNoStatus() {
        insertPaymentPlan(jdbc, "PAY_IN_4")

        assertThat(codesFound(emptySet())).isEmpty()
    }

    @Test
    fun findsNothingWhenNoPlanHasTheAskedStatus() {
        insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")

        assertThat(codesFound(retired)).isEmpty()
    }

    @Test
    fun ordersThePlansByCodeNotByTheOrderTheyWereSaved() {
        insertPaymentPlan(jdbc, "PAY_IN_4")
        insertPaymentPlan(jdbc, "MONTHS_3")
        insertPaymentPlan(jdbc, "MONTHS_12")

        assertThat(codesFound(active)).containsExactly("MONTHS_12", "MONTHS_3", "PAY_IN_4")
    }
}
