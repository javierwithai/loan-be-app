package com.javiermediavillavegas.loanapp.controller.dto

/** The query of a credit decision once its text has been read: every value is as the domain uses it. */
data class CreditDecisionQuery(
    /** The purchase, in cents. */
    val amount: Long,
)
