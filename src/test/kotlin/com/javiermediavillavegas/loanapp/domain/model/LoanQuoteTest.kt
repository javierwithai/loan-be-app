package com.javiermediavillavegas.loanapp.domain.model

import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of [LoanQuote]: its totals and its optional postponement. */
class LoanQuoteTest {

    private val march31 = LocalDate.of(2026, 3, 31)

    private fun quote(installments: List<QuoteInstallment>, postponedFrom: LocalDate? = null) = LoanQuote(
        amount = 20000,
        planCode = "MONTHS_6",
        frequency = PlanFrequency.MONTHLY,
        aprBasisPoints = 1500,
        startDate = LocalDate.of(2026, 3, 10),
        installments = installments,
        postponedFrom = postponedFrom,
    )

    private fun installment(number: Int, principal: Long, interest: Long) =
        QuoteInstallment(number, march31, principal, interest)

    @Test
    fun theTotalInterestIsTheSumOfTheInterestOfTheInstallments() {
        val quote = quote(listOf(installment(1, 9692, 750), installment(2, 9813, 629)))

        assertThat(quote.totalInterest).isEqualTo(1379)
    }

    @Test
    fun theTotalToPayIsTheSumOfTheTotalsOfTheInstallments() {
        val quote = quote(listOf(installment(1, 9692, 750), installment(2, 9813, 629)))

        assertThat(quote.totalToPay).isEqualTo(20884)
    }

    @Test
    fun withOneInstallmentTheTotalsAreThoseOfThatInstallment() {
        val quote = quote(listOf(installment(1, 20000, 250)))

        assertThat(quote.totalInterest).isEqualTo(250)
        assertThat(quote.totalToPay).isEqualTo(20250)
    }

    @Test
    fun withoutInstallmentsTheTotalsAreZero() {
        val quote = quote(emptyList())

        assertThat(quote.totalInterest).isEqualTo(0)
        assertThat(quote.totalToPay).isEqualTo(0)
    }

    @Test
    fun aQuoteIsNotPostponedByDefault() {
        assertThat(quote(listOf(installment(1, 20000, 0))).postponedFrom).isNull()
    }

    @Test
    fun aQuoteKeepsTheDateTheFirstInstallmentWouldHaveHad() {
        val quote = quote(listOf(installment(1, 20000, 0)), postponedFrom = march31)

        assertThat(quote.postponedFrom).isEqualTo(march31)
    }
}
