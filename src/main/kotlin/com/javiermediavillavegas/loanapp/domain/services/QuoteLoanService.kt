package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.AmountNotAllowedForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanRetiredException
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.QuoteLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlanByCode
import com.javiermediavillavegas.loanapp.domain.validators.QuoteValidator
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Quotes a purchase with a payment plan. */
@Service
@Transactional(readOnly = true)
class QuoteLoanService(
    private val findPaymentPlanByCode: FindPaymentPlanByCode,
    private val quoteValidator: QuoteValidator,
    private val loanScheduleCalculator: LoanScheduleCalculator,
    private val clock: Clock,
) : QuoteLoan {

    override fun quote(input: QuoteLoan.Input): QuoteLoan.Output {
        val today = LocalDate.ofInstant(Instant.now(clock), ZoneOffset.UTC)
        quoteValidator.validate(input.amount, input.startDate, today)

        val plan = findPaymentPlanByCode.find(FindPaymentPlanByCode.Input(input.planCode)).plan
            ?: throw PaymentPlanCodeNotFoundException(input.planCode)
        if (plan.status == PlanStatus.RETIRED) {
            throw PaymentPlanRetiredException(plan.code)
        }
        if (!plan.accepts(input.amount)) {
            throw AmountNotAllowedForPlanException(plan.code, plan.minAmount, plan.maxAmount)
        }

        return QuoteLoan.Output(loanScheduleCalculator.quote(plan, input.amount, input.startDate ?: today))
    }
}
