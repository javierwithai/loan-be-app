package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.CreditDeclinedException
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionResult
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionValues
import com.javiermediavillavegas.loanapp.domain.model.LoanInstallment
import com.javiermediavillavegas.loanapp.domain.model.LoanQuote
import com.javiermediavillavegas.loanapp.domain.model.LoanStatus
import com.javiermediavillavegas.loanapp.domain.model.NewLoan
import com.javiermediavillavegas.loanapp.domain.services.inports.CreateLoan
import com.javiermediavillavegas.loanapp.domain.services.inports.DecideCredit
import com.javiermediavillavegas.loanapp.domain.services.inports.QuoteLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveLoan
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Creates loans. */
@Service
@Transactional
class CreateLoanService(private val dependencies: CreateLoanDependencies) : CreateLoan {

    override fun create(input: CreateLoan.Input): CreateLoan.Output = with(dependencies) {
        userAuthorization.requireSelf(input.requestingUserId, input.userId)
        val today = LocalDate.ofInstant(Instant.now(clock), ZoneOffset.UTC)
        val violations = loanValidator.violations(input.values, today) + idempotency.violations(input.idempotencyKey)
        if (violations.isNotEmpty()) {
            throw ValidationFailedException(Subject.LOAN, violations)
        }
        idempotency.requireNotPerformed(input.idempotencyKey)
        findUser.find(FindUser.Input(input.userId)).user ?: throw UserNotFoundException(input.userId)
        findMerchant.find(FindMerchant.Input(input.values.merchantId)).merchant
            ?: throw MerchantNotFoundException(input.values.merchantId)

        val startDate = input.values.startDate ?: today
        val quote = quoteLoan.quote(QuoteLoan.Input(input.values.planCode, input.values.amount, startDate)).quote
        requireCreditApproved(input)
        val loan = saveLoan.save(SaveLoan.Input(newLoanOf(input, quote))).loan
        idempotency.markPerformed(input.idempotencyKey)
        LOG.info("Loan {} created for user {} with merchant {}", loan.id, loan.userId, loan.merchantId)
        CreateLoan.Output(loan)
    }

    /** The credit decision is the last check, once the user, the merchant and the plan are accepted. */
    private fun requireCreditApproved(input: CreateLoan.Input) = with(dependencies) {
        val values = CreditDecisionValues(input.values.amount)
        val decisionInput = DecideCredit.Input(input.requestingUserId, input.userId, values)
        val decision = decideCredit.decide(decisionInput).decision
        if (decision.result == CreditDecisionResult.DECLINED) {
            throw CreditDeclinedException(input.userId, decision.reasons)
        }
    }

    /** The loan of the quote: its schedule as it was quoted, with no installment state until something decides it. */
    private fun newLoanOf(input: CreateLoan.Input, quote: LoanQuote) = NewLoan(
        userId = input.userId,
        merchantId = input.values.merchantId,
        amount = quote.amount,
        startDate = quote.startDate,
        planCode = quote.planCode,
        frequency = quote.frequency,
        aprBasisPoints = quote.aprBasisPoints,
        status = LoanStatus.ACTIVE,
        installments = quote.installments.map {
            LoanInstallment(it.number, it.dueDate, it.principal, it.interest, state = null)
        },
        createdAt = Instant.now(dependencies.clock),
    )

    private companion object {
        val LOG = LoggerFactory.getLogger(CreateLoanService::class.java)
    }
}
