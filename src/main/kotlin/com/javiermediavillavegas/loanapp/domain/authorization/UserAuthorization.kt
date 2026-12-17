package com.javiermediavillavegas.loanapp.domain.authorization

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import org.springframework.stereotype.Component

/** Who may see a user's data: only that user. Being an operator gives no access to anyone else's. */
@Component
class UserAuthorization {

    /** Throws [ForbiddenException] unless the requesting user is the user whose data is asked for. */
    fun requireSelf(requestingUserId: Long, userId: Long) {
        if (requestingUserId != userId) {
            throw ForbiddenException()
        }
    }
}
