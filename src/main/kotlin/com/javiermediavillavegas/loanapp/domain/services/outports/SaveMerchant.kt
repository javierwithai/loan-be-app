package com.javiermediavillavegas.loanapp.domain.services.outports

import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import java.time.Instant

/** Stores a new merchant. */
fun interface SaveMerchant {

    /** Stores the merchant and gives it its id. */
    fun save(input: Input): Output

    data class Input(val values: MerchantValues, val createdAt: Instant)

    data class Output(val merchant: Merchant)
}
