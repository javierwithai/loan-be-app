package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import com.javiermediavillavegas.loanapp.domain.services.inports.GetMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.FindMerchant
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Reads merchants. */
@Service
@Transactional(readOnly = true)
class GetMerchantService(
    private val findMerchant: FindMerchant,
    private val operatorAuthorization: OperatorAuthorization,
) : GetMerchant {

    override fun get(input: GetMerchant.Input): GetMerchant.Output {
        operatorAuthorization.requireOperator(input.requestingUserId)
        val merchant = findMerchant.find(FindMerchant.Input(input.merchantId)).merchant
            ?: throw MerchantNotFoundException(input.merchantId)
        return GetMerchant.Output(merchant)
    }
}
