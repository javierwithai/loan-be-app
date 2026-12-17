package com.javiermediavillavegas.loanapp.domain.model

/**
 * The credit limit a new user starts with. It comes from the service's configuration, and changing it does not change
 * the limit of the users already registered.
 *
 * @param cents greater than 0
 */
data class DefaultCreditLimit(val cents: Long) {
    init {
        require(cents > 0) { "The default credit limit must be greater than 0" }
    }
}
