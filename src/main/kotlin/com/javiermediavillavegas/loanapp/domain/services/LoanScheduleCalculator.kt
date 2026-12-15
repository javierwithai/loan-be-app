package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import org.springframework.stereotype.Component

/**
 * The days the installments of a quote are due.
 *
 * @param dates one for each installment, in order
 * @param postponedFrom the due date the first installment would have had without the 15-day rule of the monthly plans,
 * or null when the rule did not apply
 */
data class DueDates(val dates: List<LocalDate>, val postponedFrom: LocalDate?)

/**
 * The calculation of a loan quote: when each installment is due and how much of it is principal and interest. It has
 * no state and no dependencies: the same values always give the same schedule.
 */
@Component
class LoanScheduleCalculator {

    /**
     * When the [installments] of a plan with the given [frequency] are due for a purchase made on [startDate].
     *
     * Every 2 weeks: the first one 14 days after [startDate], the next ones every 14 days. Monthly: the last day of
     * each month, the first one that of the month of [startDate] if at least 15 days are left until it, and otherwise
     * that of the next month.
     */
    fun dueDates(frequency: PlanFrequency, installments: Int, startDate: LocalDate): DueDates =
        when (frequency) {
            PlanFrequency.BIWEEKLY ->
                DueDates((1..installments).map { startDate.plusDays(BIWEEKLY_DAYS * it) }, postponedFrom = null)

            PlanFrequency.MONTHLY -> monthlyDueDates(installments, startDate)
        }

    private fun monthlyDueDates(installments: Int, startDate: LocalDate): DueDates {
        val endOfStartMonth = YearMonth.from(startDate).atEndOfMonth()
        val postponed = ChronoUnit.DAYS.between(startDate, endOfStartMonth) < MIN_DAYS_LEFT_IN_FIRST_MONTH
        val firstMonth = YearMonth.from(startDate).let { if (postponed) it.plusMonths(1) else it }

        return DueDates(
            dates = (0 until installments).map { firstMonth.plusMonths(it.toLong()).atEndOfMonth() },
            postponedFrom = if (postponed) endOfStartMonth else null,
        )
    }

    private companion object {
        const val BIWEEKLY_DAYS = 14L

        /** Fewer days than this between the start date and the end of its month, and the first installment waits. */
        const val MIN_DAYS_LEFT_IN_FIRST_MONTH = 15L
    }
}
