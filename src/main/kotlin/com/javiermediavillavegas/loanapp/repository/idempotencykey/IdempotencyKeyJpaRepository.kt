package com.javiermediavillavegas.loanapp.repository.idempotencykey

import com.javiermediavillavegas.loanapp.repository.idempotencykey.entity.IdempotencyKeyEntity
import org.springframework.data.jpa.repository.JpaRepository

/** Spring Data access to the `idempotency_key` table. Used only by [IdempotencyKeyRepository]. */
interface IdempotencyKeyJpaRepository : JpaRepository<IdempotencyKeyEntity, String>
