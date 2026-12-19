package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import com.javiermediavillavegas.loanapp.domain.model.CreditDecision
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionResult
import com.javiermediavillavegas.loanapp.domain.model.InstallmentState
import com.javiermediavillavegas.loanapp.domain.model.Loan
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.model.MaxActiveLoans
import com.javiermediavillavegas.loanapp.domain.services.inports.DecideCredit
import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoansByUser
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import com.javiermediavillavegas.loanapp.domain.validators.CreditDecisionValidator
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Decides credit: whether a user can take a loan for an amount. It is worked out every time, from the user's credit
 * limit and loans, and is neither stored nor reused.
 */
@Service
@Transactional(readOnly = true)
class DecideCreditService(
    private val userAuthorization: UserAuthorization,
    private val creditDecisionValidator: CreditDecisionValidator,
    private val findUser: FindUser,
    private val findLoansByUser: FindLoansByUser,
    private val maxActiveLoans: MaxActiveLoans,
    private val clock: Clock,
) : DecideCredit {

    override fun decide(input: DecideCredit.Input): DecideCredit.Output {
        userAuthorization.requireSelf(input.requestingUserId, input.userId)
        creditDecisionValidator.validate(input.values)
        val user = findUser.find(FindUser.Input(input.userId)).user ?: throw UserNotFoundException(input.userId)
        // TODO(2026-12-19, Javier): when loans get other statuses (specs/TODO.md), count only the ACTIVE ones.
        val loans = findLoansByUser.find(FindLoansByUser.Input(input.userId)).loans
        val today = LocalDate.ofInstant(Instant.now(clock), ZoneOffset.UTC)

        val reasons = listOfNotNull(
            amountExceedsAvailableCredit(input.values.amount, user, loans),
            hasOverdueInstallment(loans, today),
            tooManyActiveLoans(loans),
        )
        val decision = CreditDecision(input.userId, input.values.amount, reasons)
        log(decision)
        return DecideCredit.Output(decision)
    }

    private fun amountExceedsAvailableCredit(amount: Long, user: User, loans: List<Loan>): CreditDeclineReason? {
        val stillToPay = loans.flatMap { it.installments }
            .filter { it.state != InstallmentState.PAID }
            .sumOf { it.total }
        val availableCredit = maxOf(0, user.creditLimit - stillToPay)
        return if (amount > availableCredit) CreditDeclineReason.AmountExceedsAvailableCredit(availableCredit) else null
    }

    private fun hasOverdueInstallment(loans: List<Loan>, today: LocalDate): CreditDeclineReason? {
        val overdue = loans.flatMap { it.installments }
            .any { it.state == InstallmentState.NOT_PAID && it.dueDate.isBefore(today) }
        return if (overdue) CreditDeclineReason.HasOverdueInstallment else null
    }

    /** The loans the user has now: with 3 allowed, a user with 3 is declined, as taking another would be the 4th. */
    private fun tooManyActiveLoans(loans: List<Loan>): CreditDeclineReason? =
        if (loans.size >= maxActiveLoans.count) CreditDeclineReason.TooManyActiveLoans(maxActiveLoans.count) else null

    private fun log(decision: CreditDecision) {
        if (decision.result == CreditDecisionResult.APPROVED) {
            LOG.info("Credit decision for user {}: {}", decision.userId, decision.result)
        } else {
            val reasons = decision.reasons.joinToString { it.javaClass.simpleName }
            LOG.warn("Credit decision for user {}: {} ({})", decision.userId, decision.result, reasons)
        }
    }

    private companion object {
        val LOG = LoggerFactory.getLogger(DecideCreditService::class.java)
    }
}
