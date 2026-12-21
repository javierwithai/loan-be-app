package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.services.inports.ListUsers
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUsers
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Lists users. */
@Service
@Transactional(readOnly = true)
class ListUsersService(
    private val findUsers: FindUsers,
    private val operatorAuthorization: OperatorAuthorization,
) : ListUsers {

    override fun list(input: ListUsers.Input): ListUsers.Output {
        operatorAuthorization.requireOperator(input.requestingUserId)
        return ListUsers.Output(findUsers.findAll(FindUsers.Input).users)
    }
}
