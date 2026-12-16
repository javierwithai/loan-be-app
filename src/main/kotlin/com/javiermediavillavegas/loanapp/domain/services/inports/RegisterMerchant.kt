package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues

/** Registers a merchant. Only an operator can: merchants are not users and cannot register themselves. */
fun interface RegisterMerchant {

    /**
     * Registers the merchant with the registration date from the clock.
     *
     * @throws ForbiddenException if the caller is not an operator
     * @throws ValidationFailedException if the values are not valid
     */
    fun register(input: Input): Output

    data class Input(val requestingUserId: Long, val values: MerchantValues)

    data class Output(val merchant: Merchant)
}
