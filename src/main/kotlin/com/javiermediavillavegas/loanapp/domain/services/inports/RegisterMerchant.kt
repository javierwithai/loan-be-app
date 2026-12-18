package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues

/** Registers a merchant. Only an operator can: merchants are not users and cannot register themselves. */
fun interface RegisterMerchant {

    /**
     * Registers the merchant with the registration date from the clock, once for each request key.
     *
     * @throws ForbiddenException if the caller is not an operator
     * @throws ValidationFailedException if the values or the key are not valid, all the problems together
     * @throws OperationAlreadyPerformedException if the key was already used by an operation that was done
     */
    fun register(input: Input): Output

    data class Input(val requestingUserId: Long, val values: MerchantValues, val idempotencyKey: String)

    data class Output(val merchant: Merchant)
}
