package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlanByCode
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of finding a payment plan by its code through [PaymentPlanRepository]. Every test is rolled back. */
@DatabaseTest
class PaymentPlanRepositoryFindByCodeTest {

    @Autowired
    private lateinit var repository: PaymentPlanRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private fun find(code: String) = repository.find(FindPaymentPlanByCode.Input(code)).plan

    @Test
    fun findsAPlanByItsCodeWithEveryValue() {
        val id = insertPaymentPlan(jdbc, "PAY_IN_4")

        assertThat(find("PAY_IN_4")).isEqualTo(
            PaymentPlan(
                id, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE,
                Instant.parse("2026-12-14T10:15:30Z"),
            )
        )
    }

    @Test
    fun findsARetiredPlanToo() {
        insertPaymentPlan(jdbc, "PAY_IN_4", "RETIRED")

        assertThat(find("PAY_IN_4")?.status).isEqualTo(PlanStatus.RETIRED)
    }

    @Test
    fun findsAPlanWhateverTheCaseOfTheCodeAskedAndAnswersTheRealCode() {
        insertPaymentPlan(jdbc, "PAY_IN_4")

        assertThat(find("pay_in_4")?.code).isEqualTo("PAY_IN_4")
    }

    @Test
    fun findsTheAskedPlanAmongSeveral() {
        insertPaymentPlan(jdbc, "PAY_IN_4")
        insertPaymentPlan(jdbc, "MONTHS_3")
        insertPaymentPlan(jdbc, "MONTHS_6")

        assertThat(find("MONTHS_3")?.code).isEqualTo("MONTHS_3")
    }

    @Test
    fun findsNothingInAnEmptyTable() {
        assertThat(find("PAY_IN_4")).isNull()
    }

    @Test
    fun findsNothingForACodeThatNoPlanHasWhenThereAreOtherPlans() {
        insertPaymentPlan(jdbc, "PAY_IN_4")

        assertThat(find("MONTHS_3")).isNull()
    }

    @Test
    fun aCodeThatIsOnlyThePartOfAnotherOneFindsNothing() {
        insertPaymentPlan(jdbc, "PAY_IN_4")

        assertThat(find("PAY_IN_")).isNull()
    }
}
