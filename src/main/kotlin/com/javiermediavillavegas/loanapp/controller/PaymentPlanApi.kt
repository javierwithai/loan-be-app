package com.javiermediavillavegas.loanapp.controller

import org.springframework.http.MediaType

/** The path every payment plan endpoint hangs from (ARCHITECTURE.md, ROUTE DEFINITION). */
internal const val PAYMENT_PLANS_PATH = "/v1/payment-plans"

/** What groups the payment plan endpoints in the API documentation. */
internal const val PAYMENT_PLANS_TAG = "Payment plans"
internal const val PAYMENT_PLANS_TAG_DESCRIPTION = "The ways a customer can split a purchase, managed by operators."

/** The content type of the error responses, for the documentation. */
internal const val PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON_VALUE
