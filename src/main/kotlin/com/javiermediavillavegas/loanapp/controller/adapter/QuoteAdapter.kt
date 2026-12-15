package com.javiermediavillavegas.loanapp.controller.adapter

import com.javiermediavillavegas.loanapp.controller.dto.NoticeResponse
import com.javiermediavillavegas.loanapp.controller.dto.PlanFrequencyDto
import com.javiermediavillavegas.loanapp.controller.dto.QuoteInstallmentResponse
import com.javiermediavillavegas.loanapp.controller.dto.QuoteQuery
import com.javiermediavillavegas.loanapp.controller.dto.QuoteResponse
import com.javiermediavillavegas.loanapp.domain.model.LoanQuote
import com.javiermediavillavegas.loanapp.domain.services.inports.QuoteLoan
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.springframework.stereotype.Component

/** Turns the query of a loan quote into what the domain uses, and the domain's quote into the response. */
@Component
class QuoteAdapter {

    fun toInput(query: QuoteQuery): QuoteLoan.Input = QuoteLoan.Input(query.plan, query.amount, query.startDate)

    /** The notices are written here: the sentence is presentation, with the dates and month names a person reads. */
    fun toResponse(quote: LoanQuote): QuoteResponse =
        QuoteResponse(
            amount = quote.amount,
            plan = quote.planCode,
            frequency = PlanFrequencyDto.valueOf(quote.frequency.name),
            aprBasisPoints = quote.aprBasisPoints,
            startDate = quote.startDate.toString(),
            installments = quote.installments.map {
                QuoteInstallmentResponse(it.number, it.dueDate.toString(), it.principal, it.interest, it.total)
            },
            totalInterest = quote.totalInterest,
            totalToPay = quote.totalToPay,
            notices = listOfNotNull(postponedNotice(quote)),
        )

    private fun postponedNotice(quote: LoanQuote): NoticeResponse? {
        val postponedFrom = quote.postponedFrom ?: return null
        val dueDate = quote.installments.first().dueDate
        return NoticeResponse(
            code = FIRST_INSTALLMENT_POSTPONED,
            params = mapOf("dueDate" to dueDate.toString(), "postponedFrom" to postponedFrom.toString()),
            message = "Your first payment is due on ${shown(dueDate)} and not on ${shown(postponedFrom)}, because it " +
                "is a policy of the company not to charge the first installment in the current month if there are " +
                "less than $MIN_DAYS_LEFT days left in the month.",
        )
    }

    private fun shown(date: LocalDate): String = date.format(READABLE_DATE)

    private companion object {
        const val FIRST_INSTALLMENT_POSTPONED = "FIRST_INSTALLMENT_POSTPONED"
        const val MIN_DAYS_LEFT = 15
        val READABLE_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US)
    }
}
