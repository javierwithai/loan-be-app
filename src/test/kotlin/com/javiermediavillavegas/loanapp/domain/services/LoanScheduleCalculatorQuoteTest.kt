package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import java.time.Instant
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test (no mocks) of the money of [LoanScheduleCalculator.quote]. Every amount is in cents. */
class LoanScheduleCalculatorQuoteTest {

    private val calculator = LoanScheduleCalculator()

    private fun plan(installments: Int, frequency: PlanFrequency, aprBasisPoints: Int, code: String = "A_PLAN") =
        PaymentPlan(
            id = 1,
            code = code,
            name = "A plan",
            installments = installments,
            frequency = frequency,
            aprBasisPoints = aprBasisPoints,
            minAmount = 1,
            maxAmount = 10_000_000,
            status = PlanStatus.ACTIVE,
            createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        )

    private val march10 = LocalDate.of(2026, 3, 10)

    private fun quote(plan: PaymentPlan, amount: Long, start: LocalDate = march10) =
        calculator.quote(plan, amount, start)

    /** The principal, interest and total of each installment of the quote, as text, e.g. "9692/750/10442". */
    private fun parts(plan: PaymentPlan, amount: Long) =
        quote(plan, amount).installments.map { "${it.principal}/${it.interest}/${it.total}" }

    // What was asked

    @Test
    fun theQuoteRepeatsWhatWasAsked() {
        val quote = quote(plan(3, PlanFrequency.MONTHLY, 0, code = "MONTHS_3"), 30000)

        assertThat(quote.amount).isEqualTo(30000)
        assertThat(quote.planCode).isEqualTo("MONTHS_3")
        assertThat(quote.frequency).isEqualTo(PlanFrequency.MONTHLY)
        assertThat(quote.aprBasisPoints).isEqualTo(0)
        assertThat(quote.startDate).isEqualTo(march10)
    }

    @Test
    fun theInstallmentsAreNumberedFromOneWithTheirDueDates() {
        val quote = quote(plan(3, PlanFrequency.MONTHLY, 0), 30000)

        assertThat(quote.installments.map { it.number }).containsExactly(1, 2, 3)
        assertThat(quote.installments.map { it.dueDate })
            .containsExactly(LocalDate.of(2026, 3, 31), LocalDate.of(2026, 4, 30), LocalDate.of(2026, 5, 31))
    }

    @Test
    fun aQuoteSaysWhichDateTheFirstInstallmentWouldHaveHadWhenItWasPostponed() {
        val quote = quote(plan(3, PlanFrequency.MONTHLY, 0), 30000, LocalDate.of(2026, 3, 20))

        assertThat(quote.postponedFrom).isEqualTo(LocalDate.of(2026, 3, 31))
    }

    @Test
    fun aQuoteHasNoPostponementWhenTheFirstInstallmentWasNotMoved() {
        assertThat(quote(plan(3, PlanFrequency.MONTHLY, 0), 30000).postponedFrom).isNull()
    }

    // No interest

    @Test
    fun withoutInterestTheInstallmentsAreEqual() {
        assertThat(parts(plan(4, PlanFrequency.BIWEEKLY, 0), 10000))
            .containsExactly("2500/0/2500", "2500/0/2500", "2500/0/2500", "2500/0/2500")
    }

    @Test
    fun withoutInterestTheLastInstallmentTakesTheRemainingCents() {
        assertThat(parts(plan(4, PlanFrequency.BIWEEKLY, 0), 10001))
            .containsExactly("2500/0/2500", "2500/0/2500", "2500/0/2500", "2501/0/2501")
    }

    @Test
    fun withoutInterestAnInstallmentThatIsExactlyHalfACentIsRoundedUp() {
        assertThat(parts(plan(4, PlanFrequency.BIWEEKLY, 0), 10))
            .containsExactly("3/0/3", "3/0/3", "3/0/3", "1/0/1")
    }

    @Test
    fun withoutInterestTheTotalsAreTheAmount() {
        val quote = quote(plan(3, PlanFrequency.MONTHLY, 0), 30000)

        assertThat(quote.totalInterest).isEqualTo(0)
        assertThat(quote.totalToPay).isEqualTo(30000)
    }

    @Test
    fun aSingleInstallmentWithoutInterestPaysTheWholePurchase() {
        assertThat(parts(plan(1, PlanFrequency.MONTHLY, 0), 12345)).containsExactly("12345/0/12345")
    }

    // With interest

    @Test
    fun sixMonthsAt15PercentGivesTheEqualInstallmentsOfTheSpec() {
        assertThat(parts(plan(6, PlanFrequency.MONTHLY, 1500), 60000)).containsExactly(
            "9692/750/10442",
            "9813/629/10442",
            "9936/506/10442",
            "10060/382/10442",
            "10186/256/10442",
            "10313/129/10442",
        )
    }

    @Test
    fun sixMonthsAt15PercentHasTheTotalsOfTheSpec() {
        val quote = quote(plan(6, PlanFrequency.MONTHLY, 1500), 60000)

        assertThat(quote.totalInterest).isEqualTo(2652)
        assertThat(quote.totalToPay).isEqualTo(62652)
    }

    @Test
    fun twelveMonthsAt30PercentGivesALastInstallmentFourCentsSmaller() {
        assertThat(parts(plan(12, PlanFrequency.MONTHLY, 3000), 100000)).containsExactly(
            "7249/2500/9749",
            "7430/2319/9749",
            "7616/2133/9749",
            "7806/1943/9749",
            "8002/1747/9749",
            "8202/1547/9749",
            "8407/1342/9749",
            "8617/1132/9749",
            "8832/917/9749",
            "9053/696/9749",
            "9279/470/9749",
            "9507/238/9745",
        )
    }

    @Test
    fun twelveMonthsAt30PercentHasTheTotalsOfTheSpec() {
        val quote = quote(plan(12, PlanFrequency.MONTHLY, 3000), 100000)

        assertThat(quote.totalInterest).isEqualTo(16984)
        assertThat(quote.totalToPay).isEqualTo(116984)
    }

    @Test
    fun theRateOfAPeriodIsTheYearlyRateDividedBy26WhenInstallmentsAreEveryTwoWeeks() {
        assertThat(parts(plan(4, PlanFrequency.BIWEEKLY, 2600), 60000)).containsExactly(
            "14777/600/15377",
            "14925/452/15377",
            "15074/303/15377",
            "15224/152/15376",
        )
    }

    @Test
    fun aInterestThatIsExactlyHalfACentIsRoundedUp() {
        assertThat(parts(plan(1, PlanFrequency.MONTHLY, 1200), 50)).containsExactly("50/1/51")
    }

    @Test
    fun sixtyInstallmentsAtTheHighestRateAddUpToThePurchase() {
        val quote = quote(plan(60, PlanFrequency.MONTHLY, 3600), 1_000_000)

        assertThat(quote.installments).hasSize(60)
        assertThat(quote.installments.sumOf { it.principal }).isEqualTo(1_000_000)
        assertThat(quote.totalInterest).isEqualTo(1_167_979)
        assertThat(quote.totalToPay).isEqualTo(2_167_979)
    }

    @Test
    fun sixtyInstallmentsAtTheHighestRateHaveTheFirstAndTheLastInstallmentsOfTheSpec() {
        val installments = quote(plan(60, PlanFrequency.MONTHLY, 3600), 1_000_000).installments

        assertThat(installments.first().let { "${it.principal}/${it.interest}/${it.total}" })
            .isEqualTo("6133/30000/36133")
        assertThat(installments.last().let { "${it.principal}/${it.interest}/${it.total}" })
            .isEqualTo("35080/1052/36132")
    }

    // Too small

    @Test
    fun aPurchaseWhoseLastInstallmentWouldPayNothingIsTooSmall() {
        assertThatThrownBy { quote(plan(4, PlanFrequency.BIWEEKLY, 0, code = "PAY_IN_4"), 6) }
            .isInstanceOf(AmountTooSmallForPlanException::class.java)
            .extracting { (it as AmountTooSmallForPlanException).code }.isEqualTo("PAY_IN_4")
    }

    @Test
    fun aPurchaseWhoseLastInstallmentPaysOneMoreCentThanTheOthersIsNotTooSmall() {
        assertThat(parts(plan(4, PlanFrequency.BIWEEKLY, 0), 5))
            .containsExactly("1/0/1", "1/0/1", "1/0/1", "2/0/2")
    }

    // Always the same

    @Test
    fun theSameValuesGiveTheSameQuote() {
        val plan = plan(6, PlanFrequency.MONTHLY, 1500)

        assertThat(quote(plan, 60000)).isEqualTo(quote(plan, 60000))
    }
}
