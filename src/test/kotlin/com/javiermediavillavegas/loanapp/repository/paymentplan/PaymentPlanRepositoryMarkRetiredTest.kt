package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.MarkPaymentPlanRetired
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of retiring a payment plan through [PaymentPlanRepository]. Every test is rolled back. */
@DatabaseTest
class PaymentPlanRepositoryMarkRetiredTest {

    @Autowired
    private lateinit var repository: PaymentPlanRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private fun markRetired(id: Long) = repository.markRetired(MarkPaymentPlanRetired.Input(id)).retired

    private fun statusOf(id: Long) =
        jdbc.queryForObject("SELECT status FROM payment_plan WHERE id = ?", String::class.java, id)

    @Test
    fun retiresAnActivePlanAndAnswersThatItDid() {
        val id = insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")

        val retired = markRetired(id)

        assertThat(retired).isTrue()
        assertThat(statusOf(id)).isEqualTo("RETIRED")
    }

    @Test
    fun changesNothingElseOfThePlan() {
        val id = insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")
        val before = repository.find(FindPaymentPlan.Input(id)).plan!!

        markRetired(id)

        val after = repository.find(FindPaymentPlan.Input(id)).plan
        assertThat(after).isEqualTo(before.copy(status = PlanStatus.RETIRED))
    }

    @Test
    fun readingAfterwardsInTheSameTransactionSeesTheNewStatus() {
        val id = insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")
        repository.find(FindPaymentPlan.Input(id))

        markRetired(id)

        assertThat(repository.find(FindPaymentPlan.Input(id)).plan?.status).isEqualTo(PlanStatus.RETIRED)
    }

    @Test
    fun answersThatItDidNotWhenThePlanWasAlreadyRetired() {
        val id = insertPaymentPlan(jdbc, "PAY_IN_4", "RETIRED")

        assertThat(markRetired(id)).isFalse()
        assertThat(statusOf(id)).isEqualTo("RETIRED")
    }

    @Test
    fun answersThatItDidNotWhenNoPlanHasThatId() {
        assertThat(markRetired(99)).isFalse()
    }

    @Test
    fun answersThatItDidNotForAnIdThatNoPlanHasWhenThereAreOtherPlans() {
        insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")

        assertThat(markRetired(99)).isFalse()
    }

    @Test
    fun doesNotTouchTheOtherPlans() {
        val retiredOne = insertPaymentPlan(jdbc, "PAY_IN_4", "ACTIVE")
        val other = insertPaymentPlan(jdbc, "MONTHS_3", "ACTIVE")

        markRetired(retiredOne)

        assertThat(statusOf(other)).isEqualTo("ACTIVE")
    }
}
