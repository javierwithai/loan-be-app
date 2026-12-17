package com.javiermediavillavegas.loanapp.repository.merchant

import com.javiermediavillavegas.loanapp.domain.services.outports.FindMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveMerchant
import com.javiermediavillavegas.loanapp.repository.merchant.adapter.MerchantEntityAdapter
import org.springframework.stereotype.Repository

/** Stores and finds merchants in the database. */
@Repository
class MerchantRepository(
    private val jpaRepository: MerchantJpaRepository,
    private val adapter: MerchantEntityAdapter,
) : SaveMerchant, FindMerchant {

    override fun save(input: SaveMerchant.Input): SaveMerchant.Output {
        val saved = jpaRepository.saveAndFlush(adapter.toNewEntity(input.values, input.createdAt))
        return SaveMerchant.Output(adapter.toModel(saved))
    }

    override fun find(input: FindMerchant.Input): FindMerchant.Output =
        FindMerchant.Output(jpaRepository.findById(input.merchantId).orElse(null)?.let(adapter::toModel))
}
