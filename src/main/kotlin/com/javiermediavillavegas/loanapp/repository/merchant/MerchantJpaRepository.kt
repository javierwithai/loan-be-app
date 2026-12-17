package com.javiermediavillavegas.loanapp.repository.merchant

import com.javiermediavillavegas.loanapp.repository.merchant.entity.MerchantEntity
import org.springframework.data.jpa.repository.JpaRepository

/** Spring Data access to the `merchant` table. Used only by [MerchantRepository]. */
interface MerchantJpaRepository : JpaRepository<MerchantEntity, Long>
