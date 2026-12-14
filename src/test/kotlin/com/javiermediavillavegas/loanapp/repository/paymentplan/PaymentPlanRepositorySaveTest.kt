package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.SavePaymentPlan
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataAccessException
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of saving payment plans through [PaymentPlanRepository]. Every test is rolled back. */
@DatabaseTest
class PaymentPlanRepositorySaveTest {

    @Autowired
    private lateinit var repository: PaymentPlanRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private val createdAt = Instant.parse("2026-12-14T10:15:30Z")

    @Test
    fun savesTheValuesAsAnActivePlanWithAnIdAndTheDate() {
        val plan = repository.save(SavePaymentPlan.Input(payIn4Values(), createdAt)).plan

        assertThat(plan.id).isPositive()
        assertThat(plan.code).isEqualTo("PAY_IN_4")
        assertThat(plan.name).isEqualTo("Pay in 4")
        assertThat(plan.status).isEqualTo(PlanStatus.ACTIVE)
        assertThat(plan.createdAt).isEqualTo(createdAt)
    }

    @Test
    fun theSavedPlanCanBeFoundAgainWithTheSameValues() {
        val saved = repository.save(SavePaymentPlan.Input(payIn4Values(), createdAt)).plan

        val found = repository.find(FindPaymentPlan.Input(saved.id)).plan

        assertThat(found).isEqualTo(saved)
    }

    @Test
    fun keepsTheDateInWholeSecondsSoWhatItAnswersIsWhatIsStored() {
        val saved = repository.save(SavePaymentPlan.Input(payIn4Values(), Instant.parse("2026-12-14T10:15:30.987654Z")))

        assertThat(saved.plan.createdAt).isEqualTo(Instant.parse("2026-12-14T10:15:30Z"))
    }

    @Test
    fun givesEveryPlanItsOwnId() {
        val first = repository.save(SavePaymentPlan.Input(payIn4Values("PAY_IN_4"), createdAt)).plan
        val second = repository.save(SavePaymentPlan.Input(payIn4Values("MONTHS_3"), createdAt)).plan

        assertThat(first.id).isNotEqualTo(second.id)
    }

    @Test
    fun failsWithTheCodeWhenAnotherPlanHasIt() {
        repository.save(SavePaymentPlan.Input(payIn4Values("PAY_IN_4"), createdAt))

        val exception = catchThrowableOfType(PaymentPlanCodeAlreadyExistsException::class.java) {
            repository.save(SavePaymentPlan.Input(payIn4Values("PAY_IN_4"), createdAt))
        }

        assertThat(exception.code).isEqualTo("PAY_IN_4")
    }

    @Test
    fun failsWhenTheCodeBelongsToARetiredPlan() {
        insertPaymentPlan(jdbc, "PAY_IN_4", "RETIRED")

        assertThatThrownBy { repository.save(SavePaymentPlan.Input(payIn4Values("PAY_IN_4"), createdAt)) }
            .isInstanceOf(PaymentPlanCodeAlreadyExistsException::class.java)
    }

    @Test
    fun failsWhenTheCodeDiffersOnlyInCase() {
        repository.save(SavePaymentPlan.Input(payIn4Values("PAY_IN_4"), createdAt))

        assertThatThrownBy { repository.save(SavePaymentPlan.Input(payIn4Values("pay_in_4"), createdAt)) }
            .isInstanceOf(PaymentPlanCodeAlreadyExistsException::class.java)
    }

    @Test
    fun doesNotMistakeAnotherIntegrityErrorForATakenCode() {
        val invalid = payIn4Values().copy(installments = 0)

        assertThatThrownBy { repository.save(SavePaymentPlan.Input(invalid, createdAt)) }
            .isInstanceOf(DataAccessException::class.java)
            .isNotInstanceOf(PaymentPlanCodeAlreadyExistsException::class.java)
    }
}
