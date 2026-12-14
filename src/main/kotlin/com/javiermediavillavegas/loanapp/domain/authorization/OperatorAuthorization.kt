package com.javiermediavillavegas.loanapp.domain.authorization

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException

/**
 * Who is an operator: a person of our own team, who manages things like the payment plans. The service does not
 * authenticate (the gateway does); it checks here that the requesting user is allowed.
 */
class OperatorAuthorization(private val operatorIds: Set<Long>) {

    /** Throws [ForbiddenException] unless [operatorId] is an operator. A missing id is not one. */
    fun requireOperator(operatorId: Long?) {
        if (operatorId == null || operatorId !in operatorIds) {
            throw ForbiddenException()
        }
    }
}
