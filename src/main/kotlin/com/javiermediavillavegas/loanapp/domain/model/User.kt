package com.javiermediavillavegas.loanapp.domain.model

import java.time.Instant

/**
 * A person with an account on the platform. For the time being, one who is not an operator is a customer.
 *
 * @param id assigned by the login application, not by this service
 * @param age in years, as given at registration: it does not go up with time
 * @param creditLimit in cents
 */
data class User(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val age: Int,
    val email: String,
    val creditLimit: Long,
    val createdAt: Instant,
)
