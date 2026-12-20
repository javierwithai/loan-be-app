package com.javiermediavillavegas.loanapp.configuration

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * The settings about credit decisions, from `app.credit.*`.
 *
 * @param maxActiveLoans how many active loans a user can have (`app.credit.max-active-loans`). 3 unless the
 * environment says otherwise.
 */
@ConfigurationProperties("app.credit")
data class CreditProperties(val maxActiveLoans: Int = 3)
