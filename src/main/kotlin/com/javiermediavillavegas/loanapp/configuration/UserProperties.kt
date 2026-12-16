package com.javiermediavillavegas.loanapp.configuration

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * The settings about users, from `app.users.*`.
 *
 * @param defaultCreditLimit the credit limit of a new user, in cents (`app.users.default-credit-limit`). $1,500.00
 * unless the environment says otherwise.
 */
@ConfigurationProperties("app.users")
data class UserProperties(val defaultCreditLimit: Long = 150_000)
