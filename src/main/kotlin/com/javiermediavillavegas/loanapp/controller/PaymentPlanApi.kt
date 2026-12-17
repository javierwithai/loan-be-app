package com.javiermediavillavegas.loanapp.controller

import org.springframework.http.MediaType

/** The path every payment plan endpoint hangs from (ARCHITECTURE.md, ROUTE DEFINITION). */
internal const val PAYMENT_PLANS_PATH = "/v1/payment-plans"

/** What groups the payment plan endpoints in the API documentation. */
internal const val PAYMENT_PLANS_TAG = "Payment plans"
internal const val PAYMENT_PLANS_TAG_DESCRIPTION = "The ways a customer can split a purchase, managed by operators."

/** What every 400 answer says about its `errors` list, for the documentation. */
internal const val ERRORS_DESCRIPTION =
    " Each entry of `errors` has `field`, `code` (the rule that failed: REQUIRED, INVALID, NOT_A_NUMBER, " +
        "NOT_ALLOWED, MALFORMED, INVALID_FORMAT, TOO_LONG, BLANK, OUT_OF_RANGE, NOT_GREATER_THAN, " +
        "NOT_GREATER_THAN_FIELD, NOT_IN_THE_PAST, HAS_EMOJI, AT_LEAST or AT_MOST), `params` (the rule's limits in " +
        "API units, when it has any) and `message`, a sentence to show to the user as it is."

/** The content type of the error responses, for the documentation. */
internal const val PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON_VALUE
