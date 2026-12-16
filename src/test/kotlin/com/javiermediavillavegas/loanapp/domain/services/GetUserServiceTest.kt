package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.inports.GetUser
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of [GetUserService], with its dependencies mocked. */
class GetUserServiceTest {

    private val ana = User(20, "Ana", "García", 30, "ana@example.com", 150_000, Instant.parse("2026-12-17T10:15:30Z"))

    private val findUser = mock<FindUser>()
    private val userAuthorization = mock<UserAuthorization>()
    private val service = GetUserService(findUser, userAuthorization)

    @Test
    fun answersTheUserToThemselves() {
        whenever(findUser.find(FindUser.Input(20))).thenReturn(FindUser.Output(ana))

        val output = service.get(GetUser.Input(requestingUserId = 20, userId = 20))

        assertThat(output.user).isEqualTo(ana)
    }

    @Test
    fun doesNotLookForTheUserWhenTheRequestingUserIsNotAllowed() {
        whenever(userAuthorization.requireSelf(30, 20)).doThrow(ForbiddenException())

        assertThatThrownBy { service.get(GetUser.Input(requestingUserId = 30, userId = 20)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(findUser)
    }

    @Test
    fun saysThatAUserWhoIsNotRegisteredWasNotFound() {
        whenever(findUser.find(FindUser.Input(40))).thenReturn(FindUser.Output(null))

        assertThatThrownBy { service.get(GetUser.Input(requestingUserId = 40, userId = 40)) }
            .isInstanceOf(UserNotFoundException::class.java)
            .hasMessage("User 40 does not exist.")
    }
}
