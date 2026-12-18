package com.javiermediavillavegas.loanapp.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * Named objects for the tests. A loan is made from a quote, as the service does, so a test can check the loan against
 * the quote it came from instead of repeating the arithmetic.
 */
val ANAS_QUOTE = LoanQuote(
    amount = 20000,
    planCode = "MONTHS_2",
    frequency = PlanFrequency.MONTHLY,
    aprBasisPoints = 1500,
    startDate = LocalDate.of(2026, 12, 18),
    installments = listOf(
        QuoteInstallment(number = 1, dueDate = LocalDate.of(2027, 1, 31), principal = 9692, interest = 750),
        QuoteInstallment(number = 2, dueDate = LocalDate.of(2027, 2, 28), principal = 9813, interest = 629),
    ),
    postponedFrom = null,
)

/** The installment of a loan that is the copy of one of a quote. A new installment has no state. */
fun installmentOf(quoted: QuoteInstallment) = LoanInstallment(
    number = quoted.number,
    dueDate = quoted.dueDate,
    principal = quoted.principal,
    interest = quoted.interest,
    state = null,
)

/** User 20's loan with merchant 1, a copy of [ANAS_QUOTE]. */
val ANAS_LOAN = Loan(
    id = 1,
    userId = 20,
    merchantId = 1,
    amount = ANAS_QUOTE.amount,
    startDate = ANAS_QUOTE.startDate,
    planCode = ANAS_QUOTE.planCode,
    frequency = ANAS_QUOTE.frequency,
    aprBasisPoints = ANAS_QUOTE.aprBasisPoints,
    status = LoanStatus.ACTIVE,
    installments = ANAS_QUOTE.installments.map(::installmentOf),
    createdAt = Instant.parse("2026-12-18T10:15:30Z"),
)
