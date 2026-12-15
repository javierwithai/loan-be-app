package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.model.LoanQuote
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.QuoteInstallment
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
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

private const val BIWEEKLY_DAYS = 14L
private const val BIWEEKLY_PERIODS = 26L
private const val MONTHLY_PERIODS = 12L

/** Fewer days than this between the start date and the end of its month, and the first installment waits. */
private const val MIN_DAYS_LEFT_IN_FIRST_MONTH = 15L
private const val BASIS_POINTS_IN_ONE = 10_000L

/** 34 significant digits: only the results are rounded to cents. */
private val MATH = MathContext.DECIMAL128

/**
 * The calculation of a loan quote: when each installment is due and how much of it is principal and interest. It has
 * no state and no dependencies: the same values always give the same schedule.
 */
@Component
class LoanScheduleCalculator {

    /**
     * The schedule of a purchase of [amount] cents made on [startDate] with the [plan]: the due date of each
     * installment, and how much of it pays the purchase and how much is interest. All the money is in whole cents,
     * rounded half up. It does not look at the plan's limits or status.
     *
     * @throws AmountTooSmallForPlanException when an installment would pay 0 or less of the purchase
     */
    fun quote(plan: PaymentPlan, amount: Long, startDate: LocalDate): LoanQuote {
        val dueDates = dueDates(plan.frequency, plan.installments, startDate)
        val rate = ratePerPeriod(plan)
        val payment = installmentAmount(amount, plan.installments, rate)

        var unpaid = amount
        val installments = dueDates.dates.mapIndexed { index, dueDate ->
            val interest = toCents(rate.multiply(BigDecimal.valueOf(unpaid), MATH))
            val isLast = index == plan.installments - 1
            val principal = if (isLast) unpaid else payment - interest
            if (principal <= 0) {
                throw AmountTooSmallForPlanException(plan.code)
            }
            unpaid -= principal
            QuoteInstallment(index + 1, dueDate, principal, interest)
        }

        return LoanQuote(
            amount = amount,
            planCode = plan.code,
            frequency = plan.frequency,
            aprBasisPoints = plan.aprBasisPoints,
            startDate = startDate,
            installments = installments,
            postponedFrom = dueDates.postponedFrom,
        )
    }

    /** The yearly rate split in equal periods: 26 for every 2 weeks, 12 for monthly. Every period counts the same. */
    private fun ratePerPeriod(plan: PaymentPlan): BigDecimal {
        val periodsPerYear = if (plan.frequency == PlanFrequency.BIWEEKLY) BIWEEKLY_PERIODS else MONTHLY_PERIODS
        return BigDecimal.valueOf(plan.aprBasisPoints.toLong())
            .divide(BigDecimal.valueOf(BASIS_POINTS_IN_ONE), MATH)
            .divide(BigDecimal.valueOf(periodsPerYear), MATH)
    }

    /** The amount of every installment but the last one: equal payments, or equal parts without interest. */
    private fun installmentAmount(amount: Long, installments: Int, rate: BigDecimal): Long {
        val total = BigDecimal.valueOf(amount)
        if (rate.signum() == 0) {
            return toCents(total.divide(BigDecimal.valueOf(installments.toLong()), MATH))
        }
        val discount = BigDecimal.ONE.subtract(BigDecimal.ONE.add(rate).pow(-installments, MATH), MATH)
        return toCents(total.multiply(rate, MATH).divide(discount, MATH))
    }

    private fun toCents(value: BigDecimal): Long = value.setScale(0, RoundingMode.HALF_UP).longValueExact()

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
}
