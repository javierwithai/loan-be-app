package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.LoanNotFoundException
import com.javiermediavillavegas.loanapp.domain.services.inports.GetLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoan
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Reads loans. */
@Service
@Transactional(readOnly = true)
class GetLoanService(
    private val findLoan: FindLoan,
    private val userAuthorization: UserAuthorization,
) : GetLoan {

    /** A loan of another user is not found, exactly as one that does not exist: nobody learns that it exists. */
    override fun get(input: GetLoan.Input): GetLoan.Output {
        userAuthorization.requireSelf(input.requestingUserId, input.userId)
        val loan = findLoan.find(FindLoan.Input(input.loanId)).loan
            ?.takeIf { it.userId == input.userId }
            ?: throw LoanNotFoundException(input.loanId)
        return GetLoan.Output(loan)
    }
}
