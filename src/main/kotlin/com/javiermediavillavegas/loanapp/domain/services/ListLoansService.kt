package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.services.inports.ListLoans
import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoansByUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Lists loans. */
@Service
@Transactional(readOnly = true)
class ListLoansService(
    private val findLoansByUser: FindLoansByUser,
    private val userAuthorization: UserAuthorization,
) : ListLoans {

    override fun list(input: ListLoans.Input): ListLoans.Output {
        userAuthorization.requireSelf(input.requestingUserId, input.userId)
        return ListLoans.Output(findLoansByUser.find(FindLoansByUser.Input(input.userId)).loans)
    }
}
