package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.services.inports.ListLoans
import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoansByUser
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

/** Unit test (no Spring) of [ListLoansService], with its dependencies mocked. */
@Isolated
class ListLoansServiceTest {

    private val findLoansByUser = mock<FindLoansByUser>()
    private val userAuthorization = mock<UserAuthorization>()
    private val service = ListLoansService(findLoansByUser, userAuthorization)
    private val log = LogCapture(ListLoansService::class.java)

    private val newer = ANAS_LOAN.copy(id = 2)
    private val input = ListLoans.Input(requestingUserId = 20, userId = 20)

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    @Test
    fun checksTheCallerThenFindsTheLoans() {
        whenever(findLoansByUser.find(FindLoansByUser.Input(20))).thenReturn(FindLoansByUser.Output(listOf(newer)))

        service.list(input)

        inOrder(userAuthorization, findLoansByUser) {
            verify(userAuthorization).requireSelf(20, 20)
            verify(findLoansByUser).find(FindLoansByUser.Input(20))
        }
    }

    @Test
    fun answersTheLoansInTheOrderTheyWereFound() {
        whenever(findLoansByUser.find(FindLoansByUser.Input(20)))
            .thenReturn(FindLoansByUser.Output(listOf(newer, ANAS_LOAN)))

        val output = service.list(input)

        assertThat(output.loans).containsExactly(newer, ANAS_LOAN)
    }

    @Test
    fun answersNoLoansWhenTheUserHasNone() {
        whenever(findLoansByUser.find(FindLoansByUser.Input(20))).thenReturn(FindLoansByUser.Output(emptyList()))

        assertThat(service.list(input).loans).isEmpty()
    }

    @Test
    fun doesNotLookForTheLoansOfAnotherUser() {
        whenever(userAuthorization.requireSelf(30, 20)).doThrow(ForbiddenException())

        assertThatThrownBy { service.list(ListLoans.Input(requestingUserId = 30, userId = 20)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(findLoansByUser)
    }

    @Test
    fun logsNothingBecauseListingDecidesNothing() {
        whenever(findLoansByUser.find(FindLoansByUser.Input(20))).thenReturn(FindLoansByUser.Output(listOf(newer)))

        service.list(input)

        assertThat(log.lines()).isEmpty()
    }
}
