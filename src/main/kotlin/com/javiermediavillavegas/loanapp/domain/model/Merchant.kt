package com.javiermediavillavegas.loanapp.domain.model

import java.time.Instant

/** A business that sells to customers. It is not a user. */
data class Merchant(
    val id: Long,
    val name: String,
    val createdAt: Instant,
)
