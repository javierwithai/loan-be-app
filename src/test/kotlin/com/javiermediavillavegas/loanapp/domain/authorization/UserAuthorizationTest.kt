package com.javiermediavillavegas.loanapp.domain.authorization

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [UserAuthorization]: a user can only see their own data. */
class UserAuthorizationTest {

    private val authorization = UserAuthorization()

    @Test
    fun allowsAUserToSeeTheirOwnData() {
        assertThatCode { authorization.requireSelf(20, 20) }.doesNotThrowAnyException()
    }

    @Test
    fun forbidsSeeingTheDataOfAnotherUser() {
        assertThatThrownBy { authorization.requireSelf(30, 20) }.isInstanceOf(ForbiddenException::class.java)
    }
}
