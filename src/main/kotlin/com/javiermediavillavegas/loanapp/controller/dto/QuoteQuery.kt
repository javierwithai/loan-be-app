package com.javiermediavillavegas.loanapp.controller.dto

import java.time.LocalDate

/** The query of a loan quote once its text has been read: every value is as the domain uses it. */
data class QuoteQuery(
    /** The purchase, in cents. */
    val amount: Long,
    /** The code of the plan, as it was written. */
    val plan: String,
    /** The day of the purchase, or `null` when none was given. */
    val startDate: LocalDate?,
)
