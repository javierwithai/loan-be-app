package com.javiermediavillavegas.loanapp.domain.model

/** How often the installments of a payment plan are due. */
enum class PlanFrequency {
    /** Every 2 weeks. */
    BIWEEKLY,

    /** Once a month, at the end of the month. */
    MONTHLY,
}
