package com.javiermediavillavegas.loanapp.domain.exception

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the exceptions about users. */
class UserExceptionsTest {

    @Test
    fun aUserThatDoesNotExistIsNamedByItsId() {
        val exception = UserNotFoundException(99)

        assertThat(exception.userId).isEqualTo(99)
        assertThat(exception).hasMessage("User 99 does not exist.")
    }

    @Test
    fun aUserRegisteredTwiceIsNamedByItsId() {
        val exception = UserAlreadyRegisteredException(20)

        assertThat(exception.userId).isEqualTo(20)
        assertThat(exception).hasMessage("User 20 is already registered.")
    }

    @Test
    fun aTakenEmailIsToldWithoutSayingWhichOne() {
        val exception = EmailAlreadyRegisteredException()

        assertThat(exception).hasMessage("That email address is already registered.")
    }
}
