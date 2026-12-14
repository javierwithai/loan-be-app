package com.javiermediavillavegas.loanapp.domain.exception

/**
 * One value that breaks a rule of the domain.
 *
 * @param property the name of the value, in domain terms (e.g. `installments`)
 * @param message what is wrong, for humans; may change, clients must not rely on it
 */
data class DomainViolation(val property: String, val message: String)
