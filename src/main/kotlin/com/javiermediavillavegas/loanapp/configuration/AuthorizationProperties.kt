package com.javiermediavillavegas.loanapp.configuration

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Who is allowed to do what, from `app.authorization.*`.
 *
 * @param operatorIds the ids of the operators (`app.authorization.operator-ids=1,2`). Empty by default: nobody is an
 * operator unless the environment says so.
 */
@ConfigurationProperties("app.authorization")
data class AuthorizationProperties(val operatorIds: Set<Long> = emptySet())
