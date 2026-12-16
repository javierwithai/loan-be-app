package com.javiermediavillavegas.loanapp.repository.merchant

import com.javiermediavillavegas.loanapp.domain.services.outports.SaveMerchant
import org.springframework.stereotype.Repository

/** Stores merchants. */
@Repository
class MerchantRepository : SaveMerchant {

    // TODO(2026-12-17, Javier) LOAN_APP-7: implemented in Repositories (task 11).
    override fun save(input: SaveMerchant.Input): SaveMerchant.Output =
        throw UnsupportedOperationException("Not implemented yet")
}
