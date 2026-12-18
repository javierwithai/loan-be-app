package com.javiermediavillavegas.loanapp.controller.adapter

import com.javiermediavillavegas.loanapp.controller.dto.MerchantResponse
import com.javiermediavillavegas.loanapp.controller.dto.RegisterMerchantRequest
import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterMerchant
import org.springframework.stereotype.Component

/** Turns the controller's DTOs into what the domain uses, and the domain's merchants into DTOs. */
@Component
class MerchantAdapter {

    /** The request must have been validated: the name is not null, which is why `!!` is safe here. */
    fun toRegisterInput(
        userId: Long,
        idempotencyKey: String,
        request: RegisterMerchantRequest,
    ): RegisterMerchant.Input =
        RegisterMerchant.Input(
            requestingUserId = userId,
            values = MerchantValues(request.name!!),
            idempotencyKey = idempotencyKey,
        )

    fun toResponse(merchant: Merchant): MerchantResponse =
        MerchantResponse(id = merchant.id, name = merchant.name, createdAt = merchant.createdAt)
}
