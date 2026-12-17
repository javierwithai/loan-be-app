package com.javiermediavillavegas.loanapp.domain.model

/** The values a user is registered with, as given, before they are checked. */
data class UserValues(
    val firstName: String,
    val lastName: String,
    val age: Int,
    val email: String,
)
