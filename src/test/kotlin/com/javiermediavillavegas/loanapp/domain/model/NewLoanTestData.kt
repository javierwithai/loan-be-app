package com.javiermediavillavegas.loanapp.domain.model

import java.time.Instant

/** The moment the tests create loans, and so the `createdAt` of what is saved. */
val NOW: Instant = Instant.parse("2026-12-18T10:15:30Z")

/** What is saved for user 20 with merchant 1: the loan of [ANAS_QUOTE], active, with no installment state. */
val ANAS_NEW_LOAN = NewLoan(
    userId = 20,
    merchantId = 1,
    amount = ANAS_QUOTE.amount,
    startDate = ANAS_QUOTE.startDate,
    planCode = ANAS_QUOTE.planCode,
    frequency = ANAS_QUOTE.frequency,
    aprBasisPoints = ANAS_QUOTE.aprBasisPoints,
    status = LoanStatus.ACTIVE,
    installments = ANAS_QUOTE.installments.map(::installmentOf),
    createdAt = NOW,
)
