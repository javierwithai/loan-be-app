package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.LoanNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.services.inports.GetLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoan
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

/** Unit test (no Spring) of [GetLoanService], with its dependencies mocked. */
@Isolated
class GetLoanServiceTest {

    private val findLoan = mock<FindLoan>()
    private val userAuthorization = mock<UserAuthorization>()
    private val service = GetLoanService(findLoan, userAuthorization)
    private val log = LogCapture(GetLoanService::class.java)

    private val input = GetLoan.Input(requestingUserId = 20, userId = 20, loanId = 1)

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    @Test
    fun checksTheCallerThenFindsTheLoan() {
        whenever(findLoan.find(FindLoan.Input(1))).thenReturn(FindLoan.Output(ANAS_LOAN))

        service.get(input)

        inOrder(userAuthorization, findLoan) {
            verify(userAuthorization).requireSelf(20, 20)
            verify(findLoan).find(FindLoan.Input(1))
        }
    }

    @Test
    fun answersTheLoan() {
        whenever(findLoan.find(FindLoan.Input(1))).thenReturn(FindLoan.Output(ANAS_LOAN))

        assertThat(service.get(input).loan).isEqualTo(ANAS_LOAN)
    }

    @Test
    fun saysTheLoanWasNotFoundWhenNoLoanHasThatId() {
        whenever(findLoan.find(FindLoan.Input(1))).thenReturn(FindLoan.Output(null))

        assertThatThrownBy { service.get(input) }
            .isInstanceOfSatisfying(LoanNotFoundException::class.java) { assertThat(it.loanId).isEqualTo(1) }
    }

    @Test
    fun saysTheLoanWasNotFoundWhenItBelongsToAnotherUser() {
        whenever(findLoan.find(FindLoan.Input(1))).thenReturn(FindLoan.Output(ANAS_LOAN.copy(userId = 30)))

        assertThatThrownBy { service.get(input) }
            .isInstanceOfSatisfying(LoanNotFoundException::class.java) { assertThat(it.loanId).isEqualTo(1) }
    }

    @Test
    fun doesNotLookForTheLoanOfAnotherUser() {
        whenever(userAuthorization.requireSelf(30, 20)).doThrow(ForbiddenException())

        assertThatThrownBy { service.get(input.copy(requestingUserId = 30)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(findLoan)
    }

    @Test
    fun logsNothingBecauseReadingDecidesNothing() {
        whenever(findLoan.find(FindLoan.Input(1))).thenReturn(FindLoan.Output(ANAS_LOAN))

        service.get(input)

        assertThat(log.lines()).isEmpty()
    }
}
