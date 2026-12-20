package com.javiermediavillavegas.loanapp.domain.model

/**
 * How many active loans a user can have: with 3, the 4th is declined. It comes from the service's configuration.
 *
 * @param count greater than 0
 */
data class MaxActiveLoans(val count: Int) {
    init {
        require(count > 0) { "The maximum number of active loans must be greater than 0" }
    }
}
