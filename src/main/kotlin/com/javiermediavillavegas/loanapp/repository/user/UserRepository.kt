package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.domain.services.outports.SaveUser
import org.springframework.stereotype.Repository

/** Stores users. */
@Repository
class UserRepository : SaveUser {

    // TODO(2026-12-17, Javier) LOAN_APP-7: implemented in Repositories (task 10).
    override fun save(input: SaveUser.Input): SaveUser.Output =
        throw UnsupportedOperationException("Not implemented yet")
}
