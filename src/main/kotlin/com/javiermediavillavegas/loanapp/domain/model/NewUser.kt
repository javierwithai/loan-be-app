package com.javiermediavillavegas.loanapp.domain.model

import java.time.Instant

/**
 * A user that is going to be stored: a [User] whose id may not be known yet.
 *
 * @param id the id the caller gave, or null when the repository has to assign it
 * @param age in years, as given at registration
 * @param creditLimit in cents
 */
data class NewUser(
    val id: Long?,
    val firstName: String,
    val lastName: String,
    val age: Int,
    val email: String,
    val creditLimit: Long,
    val createdAt: Instant,
)
