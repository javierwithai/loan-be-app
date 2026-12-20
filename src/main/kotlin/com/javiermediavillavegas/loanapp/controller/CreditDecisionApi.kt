package com.javiermediavillavegas.loanapp.controller

/** The path of the credit decision endpoint: a decision is about a user (ARCHITECTURE.md, ROUTE DEFINITION). */
internal const val CREDIT_DECISIONS_PATH = "$USERS_PATH/{userId}/credit-decisions"

/** What groups the credit decision endpoint in the API documentation. */
internal const val CREDIT_DECISIONS_TAG = "Credit decisions"
internal const val CREDIT_DECISIONS_TAG_DESCRIPTION = "Whether a user could take a loan for an amount, and why not."
