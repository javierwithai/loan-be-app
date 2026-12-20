package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.services.inports.DecideCredit
import com.javiermediavillavegas.loanapp.domain.services.inports.QuoteLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveLoan
import com.javiermediavillavegas.loanapp.domain.validators.LoanValidator
import java.time.Clock
import org.springframework.stereotype.Component

/**
 * Everything [CreateLoanService] works with, in one object: creating a loan joins eight steps, and as separate
 * constructor parameters they are too many to read (and detekt refuses them). Spring injects each one here.
 */
@Component
data class CreateLoanDependencies(
    val userAuthorization: UserAuthorization,
    val loanValidator: LoanValidator,
    val idempotency: IdempotencyComponent,
    val findUser: FindUser,
    val findMerchant: FindMerchant,
    val quoteLoan: QuoteLoan,
    val decideCredit: DecideCredit,
    val saveLoan: SaveLoan,
    val clock: Clock,
)
