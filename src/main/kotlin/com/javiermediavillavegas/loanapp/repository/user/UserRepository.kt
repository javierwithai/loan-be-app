package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveUser
import org.springframework.stereotype.Repository

/** Stores and finds users. */
@Repository
class UserRepository : SaveUser, FindUser {

    // TODO(2026-12-17, Javier) LOAN_APP-7: implemented in Repositories (task 10).
    override fun save(input: SaveUser.Input): SaveUser.Output =
        throw UnsupportedOperationException("Not implemented yet")

    // TODO(2026-12-17, Javier) LOAN_APP-7: implemented in Repositories (task 10).
    override fun find(input: FindUser.Input): FindUser.Output =
        throw UnsupportedOperationException("Not implemented yet")
}
