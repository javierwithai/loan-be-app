package com.javiermediavillavegas.loanapp.domain.exception

/**
 * What a problem is about. Two resources can have a field with the same name (a plan's `name`, a merchant's), so the
 * words for it are chosen by subject and field. No subject is the default.
 */
enum class Subject {
    PAYMENT_PLAN,
    QUOTE,
    USER,
    MERCHANT,
    LOAN,
    CREDIT_DECISION,

    /** The request itself and no resource: who is asking, a body that cannot be read, an unknown endpoint. */
    REQUEST,
}
