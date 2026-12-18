package com.javiermediavillavegas.loanapp.domain.model

/** Loan values for the tests, with no start date. A test says with `copy` only what differs. */
val ANAS_VALUES = LoanValues(
    merchantId = 1,
    amount = 10000,
    planCode = "PAY_IN_4",
    startDate = null,
)
