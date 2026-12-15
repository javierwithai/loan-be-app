package com.javiermediavillavegas.loanapp.domain.exception

/**
 * One value that breaks a rule of the domain.
 *
 * @param property the name of the value, in domain terms (e.g. `installments`)
 * @param rule the kind of rule it broke
 * @param params the rule's limits, as the rule's documentation names them (e.g. `min` and `max`)
 */
data class DomainViolation(
    val property: String,
    val rule: ViolationRule,
    val params: Map<String, Any> = emptyMap(),
)
