package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.inports.ListUsers
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUsers
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of [ListUsersService], with its dependencies mocked. */
@Isolated
class ListUsersServiceTest {

    private val findUsers = mock<FindUsers>()
    private val operatorAuthorization = mock<OperatorAuthorization>()
    private val service = ListUsersService(findUsers, operatorAuthorization)
    private val log = LogCapture(ListUsersService::class.java)

    private val ana = User(20, "Ana", "García", 30, "ana@example.com", 150_000, Instant.parse("2026-12-16T10:15:30Z"))
    private val luis = User(30, "Luis", "Pérez", 18, "luis@example.com", 150_000, Instant.parse("2026-12-18T10:15:30Z"))

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    @Test
    fun checksThatTheCallerIsAnOperatorThenFindsTheUsers() {
        whenever(findUsers.findAll(FindUsers.Input)).thenReturn(FindUsers.Output(listOf(ana)))

        service.list(ListUsers.Input(requestingUserId = 1))

        inOrder(operatorAuthorization, findUsers) {
            verify(operatorAuthorization).requireOperator(1)
            verify(findUsers).findAll(FindUsers.Input)
        }
    }

    @Test
    fun answersTheUsersInTheOrderTheyWereFound() {
        whenever(findUsers.findAll(FindUsers.Input)).thenReturn(FindUsers.Output(listOf(luis, ana)))

        val output = service.list(ListUsers.Input(requestingUserId = 1))

        assertThat(output.users).containsExactly(luis, ana)
    }

    @Test
    fun answersNoUsersWhenNobodyIsRegistered() {
        whenever(findUsers.findAll(FindUsers.Input)).thenReturn(FindUsers.Output(emptyList()))

        assertThat(service.list(ListUsers.Input(requestingUserId = 1)).users).isEmpty()
    }

    @Test
    fun doesNotLookForTheUsersWhenTheCallerIsNotAnOperator() {
        whenever(operatorAuthorization.requireOperator(20)).doThrow(ForbiddenException())

        assertThatThrownBy { service.list(ListUsers.Input(requestingUserId = 20)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(findUsers)
    }

    @Test
    fun logsNothingBecauseListingDecidesNothing() {
        whenever(findUsers.findAll(FindUsers.Input)).thenReturn(FindUsers.Output(listOf(ana)))

        service.list(ListUsers.Input(requestingUserId = 1))

        assertThat(log.lines()).isEmpty()
    }
}
