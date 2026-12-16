package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.services.inports.GetUser
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Reads users. */
@Service
@Transactional(readOnly = true)
class GetUserService(
    private val findUser: FindUser,
    private val userAuthorization: UserAuthorization,
) : GetUser {

    override fun get(input: GetUser.Input): GetUser.Output {
        userAuthorization.requireSelf(input.requestingUserId, input.userId)
        val user = findUser.find(FindUser.Input(input.userId)).user ?: throw UserNotFoundException(input.userId)
        return GetUser.Output(user)
    }
}
