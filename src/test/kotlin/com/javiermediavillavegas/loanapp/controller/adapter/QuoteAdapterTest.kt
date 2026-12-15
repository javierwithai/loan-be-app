package com.javiermediavillavegas.loanapp.controller.adapter

import com.javiermediavillavegas.loanapp.controller.dto.NoticeResponse
import com.javiermediavillavegas.loanapp.controller.dto.PlanFrequencyDto
import com.javiermediavillavegas.loanapp.controller.dto.QuoteInstallmentResponse
import com.javiermediavillavegas.loanapp.controller.dto.QuoteQuery
import com.javiermediavillavegas.loanapp.domain.model.LoanQuote
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.QuoteInstallment
import com.javiermediavillavegas.loanapp.domain.services.inports.QuoteLoan
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [QuoteAdapter]: the query into the use case's input, and the quote into the response. */
class QuoteAdapterTest {

    private val adapter = QuoteAdapter()

    private fun date(text: String) = LocalDate.parse(text)

    private fun quote(
        start: String,
        postponedFrom: String?,
        vararg installments: QuoteInstallment,
    ) = LoanQuote(
        amount = 20000,
        planCode = "MONTHS_6",
        frequency = PlanFrequency.MONTHLY,
        aprBasisPoints = 1500,
        startDate = date(start),
        installments = installments.toList(),
        postponedFrom = postponedFrom?.let(::date),
    )

    private val onTime = quote(
        "2026-03-10",
        null,
        QuoteInstallment(1, date("2026-03-31"), 9692, 750),
        QuoteInstallment(2, date("2026-04-30"), 9813, 629),
    )

    @Test
    fun theInputHasThePlanTheAmountAndTheStartDateOfTheQuery() {
        assertThat(adapter.toInput(QuoteQuery(30000, "MONTHS_3", date("2026-03-20"))))
            .isEqualTo(QuoteLoan.Input("MONTHS_3", 30000, date("2026-03-20")))
    }

    @Test
    fun theInputKeepsAMissingStartDateMissing() {
        assertThat(adapter.toInput(QuoteQuery(30000, "MONTHS_3", null)).startDate).isNull()
    }

    @Test
    fun theResponseRepeatsWhatWasAskedAsTextAndNumbers() {
        val response = adapter.toResponse(onTime)

        assertThat(response.amount).isEqualTo(20000)
        assertThat(response.plan).isEqualTo("MONTHS_6")
        assertThat(response.frequency).isEqualTo(PlanFrequencyDto.MONTHLY)
        assertThat(response.aprBasisPoints).isEqualTo(1500)
        assertThat(response.startDate).isEqualTo("2026-03-10")
    }

    @Test
    fun theResponseHasEveryInstallmentWithItsTotal() {
        assertThat(adapter.toResponse(onTime).installments).containsExactly(
            QuoteInstallmentResponse(1, "2026-03-31", 9692, 750, 10442),
            QuoteInstallmentResponse(2, "2026-04-30", 9813, 629, 10442),
        )
    }

    @Test
    fun theResponseHasTheTotals() {
        val response = adapter.toResponse(onTime)

        assertThat(response.totalInterest).isEqualTo(1379)
        assertThat(response.totalToPay).isEqualTo(20884)
    }

    @Test
    fun withoutPostponementThereAreNoNotices() {
        assertThat(adapter.toResponse(onTime).notices).isEmpty()
    }

    @Test
    fun aPostponedFirstInstallmentHasANoticeThatSaysWhyAndWhenItIsDue() {
        val postponed = quote(
            "2026-03-20",
            "2026-03-31",
            QuoteInstallment(1, date("2026-04-30"), 10000, 0),
        )

        assertThat(adapter.toResponse(postponed).notices).containsExactly(
            NoticeResponse(
                code = "FIRST_INSTALLMENT_POSTPONED",
                params = mapOf("dueDate" to "2026-04-30", "postponedFrom" to "2026-03-31"),
                message = "Your first payment is due on April 30, 2026 and not on March 31, 2026, because it is a " +
                    "policy of the company not to charge the first installment in the current month if there are " +
                    "less than 15 days left in the month.",
            )
        )
    }

    @Test
    fun theNoticeWritesEachDateWithItsOwnYear() {
        val postponed = quote(
            "2026-12-20",
            "2026-12-31",
            QuoteInstallment(1, date("2027-01-31"), 10000, 0),
        )

        assertThat(adapter.toResponse(postponed).notices.single().message).isEqualTo(
            "Your first payment is due on January 31, 2027 and not on December 31, 2026, because it is a " +
                "policy of the company not to charge the first installment in the current month if there are " +
                "less than 15 days left in the month."
        )
    }
}
