package com.javiermediavillavegas.loanapp.repository.merchant

import com.javiermediavillavegas.loanapp.domain.services.outports.FindMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveMerchant
import org.springframework.stereotype.Repository

/** Stores and finds merchants. */
@Repository
class MerchantRepository : SaveMerchant, FindMerchant {

    // TODO(2026-12-17, Javier) LOAN_APP-7: implemented in Repositories (task 11).
    override fun save(input: SaveMerchant.Input): SaveMerchant.Output =
        throw UnsupportedOperationException("Not implemented yet")

    // TODO(2026-12-17, Javier) LOAN_APP-7: implemented in Repositories (task 11).
    override fun find(input: FindMerchant.Input): FindMerchant.Output =
        throw UnsupportedOperationException("Not implemented yet")
}
