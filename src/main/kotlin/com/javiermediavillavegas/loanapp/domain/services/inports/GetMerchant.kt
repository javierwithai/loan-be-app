package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.Merchant

/** Reads a merchant. Only an operator can. */
fun interface GetMerchant {

    /**
     * @throws ForbiddenException if the caller is not an operator
     * @throws MerchantNotFoundException if no merchant has that id
     */
    fun get(input: Input): Output

    data class Input(val requestingUserId: Long, val merchantId: Long)

    data class Output(val merchant: Merchant)
}
