package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.AmountNotAllowedForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.LoanQuote
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.QuoteLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlanByCode
import com.javiermediavillavegas.loanapp.domain.validators.QuoteValidator
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of quoting a loan in [QuoteLoanService], with its dependencies mocked. */
class QuoteLoanServiceTest {

    // 23:30 UTC on December 15: already the 16th in Spain, so the test shows that today is the date in UTC.
    private val clock = Clock.fixed(Instant.parse("2026-12-15T23:30:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 15)
    private val plan = PaymentPlan(
        1, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE, clock.instant(),
    )
    private val quote = LoanQuote(10000, "PAY_IN_4", PlanFrequency.BIWEEKLY, 0, today, emptyList(), null)

    private val findPaymentPlanByCode = mock<FindPaymentPlanByCode>()
    private val quoteValidator = mock<QuoteValidator>()
    private val loanScheduleCalculator = mock<LoanScheduleCalculator>()
    private val service = QuoteLoanService(findPaymentPlanByCode, quoteValidator, loanScheduleCalculator, clock)

    private fun planIsStored(stored: PaymentPlan?, code: String = "PAY_IN_4") {
        whenever(findPaymentPlanByCode.find(FindPaymentPlanByCode.Input(code)))
            .thenReturn(FindPaymentPlanByCode.Output(stored))
    }

    private fun quoteIs(amount: Long, startDate: LocalDate) {
        whenever(loanScheduleCalculator.quote(plan, amount, startDate)).thenReturn(quote)
    }

    private fun ask(amount: Long = 10000, startDate: LocalDate? = LocalDate.of(2026, 12, 20), code: String = "PAY_IN_4") =
        service.quote(QuoteLoan.Input(code, amount, startDate))

    @Test
    fun validatesTheValuesThenFindsThePlanThenCalculates() {
        planIsStored(plan)
        quoteIs(10000, LocalDate.of(2026, 12, 20))

        ask(10000, LocalDate.of(2026, 12, 20))

        inOrder(quoteValidator, findPaymentPlanByCode, loanScheduleCalculator) {
            verify(quoteValidator).validate(10000, LocalDate.of(2026, 12, 20), today)
            verify(findPaymentPlanByCode).find(FindPaymentPlanByCode.Input("PAY_IN_4"))
            verify(loanScheduleCalculator).quote(plan, 10000, LocalDate.of(2026, 12, 20))
        }
    }

    @Test
    fun answersTheQuoteTheCalculatorMade() {
        planIsStored(plan)
        quoteIs(10000, LocalDate.of(2026, 12, 20))

        assertThat(ask(10000, LocalDate.of(2026, 12, 20)).quote).isEqualTo(quote)
    }

    @Test
    fun withoutAStartDateTheStartDateIsTodayInUtc() {
        planIsStored(plan)
        quoteIs(10000, today)

        ask(10000, startDate = null)

        verify(quoteValidator).validate(10000, null, today)
        verify(loanScheduleCalculator).quote(plan, 10000, today)
    }

    @Test
    fun whenTheValuesAreWrongTheyAreReportedAndNothingElseHappens() {
        val violations = listOf(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0)))
        doThrow(ValidationFailedException(Subject.QUOTE, violations)).whenever(quoteValidator).validate(0, null, today)

        val exception = catchThrowableOfType(ValidationFailedException::class.java) { ask(0, startDate = null) }

        assertThat(exception.violations).isEqualTo(violations)
        verifyNoInteractions(findPaymentPlanByCode, loanScheduleCalculator)
    }

    @Test
    fun whenNoPlanHasTheCodeItSaysWhichOneAndDoesNotCalculate() {
        planIsStored(null, code = "NOPE")

        val exception = catchThrowableOfType(PaymentPlanCodeNotFoundException::class.java) { ask(code = "NOPE") }

        assertThat(exception.code).isEqualTo("NOPE")
        verifyNoInteractions(loanScheduleCalculator)
    }

    @Test
    fun whenThePlanIsRetiredItSaysWhichOneAndDoesNotCalculate() {
        planIsStored(plan.copy(status = PlanStatus.RETIRED))

        val exception = catchThrowableOfType(PaymentPlanRetiredException::class.java) { ask() }

        assertThat(exception.code).isEqualTo("PAY_IN_4")
        verifyNoInteractions(loanScheduleCalculator)
    }

    @Test
    fun aRetiredPlanIsReportedEvenIfTheAmountIsOutsideItsLimits() {
        planIsStored(plan.copy(status = PlanStatus.RETIRED))

        assertThatThrownBy { ask(amount = 1) }.isInstanceOf(PaymentPlanRetiredException::class.java)
    }

    @Test
    fun anAmountOneCentBelowTheMinimumIsNotAllowedAndTheExceptionCarriesTheLimits() {
        planIsStored(plan)

        val exception = catchThrowableOfType(AmountNotAllowedForPlanException::class.java) { ask(amount = 4999) }

        assertThat(exception.code).isEqualTo("PAY_IN_4")
        assertThat(exception.minAmount).isEqualTo(5000)
        assertThat(exception.maxAmount).isEqualTo(100000)
        verifyNoInteractions(loanScheduleCalculator)
    }

    @Test
    fun anAmountOneCentAboveTheMaximumIsNotAllowed() {
        planIsStored(plan)

        assertThatThrownBy { ask(amount = 100001) }.isInstanceOf(AmountNotAllowedForPlanException::class.java)
    }

    @Test
    fun theMinimumAmountIsAllowed() {
        planIsStored(plan)
        quoteIs(5000, LocalDate.of(2026, 12, 20))

        assertThat(ask(amount = 5000).quote).isEqualTo(quote)
    }

    @Test
    fun theMaximumAmountIsAllowed() {
        planIsStored(plan)
        quoteIs(100000, LocalDate.of(2026, 12, 20))

        assertThat(ask(amount = 100000).quote).isEqualTo(quote)
    }

    @Test
    fun whenTheCalculatorSaysTheAmountIsTooSmallItIsNotHidden() {
        planIsStored(plan)
        whenever(loanScheduleCalculator.quote(any(), any(), any())).doThrow(AmountTooSmallForPlanException("PAY_IN_4"))

        assertThatThrownBy { ask() }.isInstanceOf(AmountTooSmallForPlanException::class.java)
    }
}
