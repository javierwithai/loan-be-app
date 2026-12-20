package com.javiermediavillavegas.loanapp.domain.model

/**
 * The values a credit decision is asked for with, as given, before they are checked. Who asks comes apart: it is the
 * signed-in user.
 *
 * @param amount the purchase, in cents
 */
data class CreditDecisionValues(val amount: Long)
