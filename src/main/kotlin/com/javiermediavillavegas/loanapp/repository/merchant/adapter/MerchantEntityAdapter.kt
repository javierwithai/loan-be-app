package com.javiermediavillavegas.loanapp.repository.merchant.adapter

import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import com.javiermediavillavegas.loanapp.repository.merchant.entity.MerchantEntity
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.springframework.stereotype.Component

/** Turns [MerchantEntity] into the domain model and the values of a new merchant into an entity. */
@Component
class MerchantEntityAdapter {

    /** @throws IllegalStateException if the entity has no id: it was never saved */
    fun toModel(entity: MerchantEntity): Merchant =
        Merchant(
            id = checkNotNull(entity.id) { "The merchant has no id: it was never saved" },
            name = entity.name,
            createdAt = entity.createdAt,
        )

    /**
     * An entity without an id: the database gives it one when it is saved. The date is cut to whole seconds (not
     * rounded up), as the column keeps them.
     */
    fun toNewEntity(values: MerchantValues, createdAt: Instant): MerchantEntity =
        MerchantEntity().apply {
            name = values.name
            this.createdAt = createdAt.truncatedTo(ChronoUnit.SECONDS)
        }
}
