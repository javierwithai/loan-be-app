package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.Merchant

/** Looks for a merchant by id. */
fun interface FindMerchant {

    fun find(input: Input): Output

    data class Input(val merchantId: Long)

    /** The merchant, or `null` if no merchant has that id. */
    data class Output(val merchant: Merchant?)
}
