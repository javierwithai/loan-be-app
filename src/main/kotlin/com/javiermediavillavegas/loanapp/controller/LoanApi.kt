package com.javiermediavillavegas.loanapp.controller

/** The path every loan endpoint hangs from: loans belong to a user (ARCHITECTURE.md, ROUTE DEFINITION). */
internal const val LOANS_PATH = "$USERS_PATH/{userId}/loans"

/** What groups the loan endpoints in the API documentation. */
internal const val LOANS_TAG = "Loans"
internal const val LOANS_TAG_DESCRIPTION = "The loans a user takes to pay a purchase from a merchant in installments."
