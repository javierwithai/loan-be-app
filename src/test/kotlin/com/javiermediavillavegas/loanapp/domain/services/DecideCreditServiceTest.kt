package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.ANAS_DECISION_VALUES
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason.AmountExceedsAvailableCredit
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason.HasOverdueInstallment
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason.TooManyActiveLoans
import com.javiermediavillavegas.loanapp.domain.model.CreditDecision
import com.javiermediavillavegas.loanapp.domain.model.InstallmentState
import com.javiermediavillavegas.loanapp.domain.model.InstallmentState.NOT_PAID
import com.javiermediavillavegas.loanapp.domain.model.InstallmentState.PAID
import com.javiermediavillavegas.loanapp.domain.model.Loan
import com.javiermediavillavegas.loanapp.domain.model.LoanInstallment
import com.javiermediavillavegas.loanapp.domain.model.MaxActiveLoans
import com.javiermediavillavegas.loanapp.domain.model.NOW
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.inports.DecideCredit
import com.javiermediavillavegas.loanapp.domain.services.outports.FindLoansByUser
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import com.javiermediavillavegas.loanapp.domain.validators.CreditDecisionValidator
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of [DecideCreditService], with its dependencies mocked. Today is December 18, 2026. */
@Isolated
class DecideCreditServiceTest {

    private val yesterday = LocalDate.of(2026, 12, 17)
    private val today = LocalDate.of(2026, 12, 18)
    private val nextMonth = LocalDate.of(2027, 1, 18)

    /** Ana, with the default credit limit of $1,500.00. */
    private val ana = User(20, "Ana", "García", 30, "ana@example.com", 150_000, NOW)

    private val userAuthorization = mock<UserAuthorization>()
    private val validator = mock<CreditDecisionValidator>()
    private val findUser = mock<FindUser>()
    private val findLoansByUser = mock<FindLoansByUser>()
    private val service = DecideCreditService(
        userAuthorization,
        validator,
        findUser,
        findLoansByUser,
        MaxActiveLoans(3),
        Clock.fixed(NOW, ZoneOffset.UTC),
    )
    private val log = LogCapture(DecideCreditService::class.java)

    @BeforeEach
    fun anaIsRegisteredAndHasNoLoans() {
        whenever(findUser.find(FindUser.Input(20))).thenReturn(FindUser.Output(ana))
        anaHasTheLoans()
    }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    private fun anaHasTheLoans(vararg loans: Loan) {
        whenever(findLoansByUser.find(FindLoansByUser.Input(20))).thenReturn(FindLoansByUser.Output(loans.toList()))
    }

    private fun loan(id: Long, vararg installments: LoanInstallment) =
        ANAS_LOAN.copy(id = id, installments = installments.toList())

    /** An installment with no interest. */
    private fun installment(number: Int, dueDate: LocalDate, total: Long, state: InstallmentState?) =
        LoanInstallment(number, dueDate, principal = total, interest = 0, state = state)

    private fun decisionFor(amount: Long): CreditDecision =
        service.decide(DecideCredit.Input(20, 20, ANAS_DECISION_VALUES.copy(amount = amount))).decision

    @Test
    fun checksTheCallerThenValidatesThenLooksUpTheUserThenTheLoans() {
        decisionFor(10000)

        inOrder(userAuthorization, validator, findUser, findLoansByUser) {
            verify(userAuthorization).requireSelf(20, 20)
            verify(validator).validate(ANAS_DECISION_VALUES)
            verify(findUser).find(FindUser.Input(20))
            verify(findLoansByUser).find(FindLoansByUser.Input(20))
        }
    }

    @Test
    fun refusesAnotherUserBeforeDoingAnythingElse() {
        whenever(userAuthorization.requireSelf(21, 20)).doThrow(ForbiddenException())

        assertThatThrownBy { service.decide(DecideCredit.Input(21, 20, ANAS_DECISION_VALUES)) }
            .isInstanceOf(ForbiddenException::class.java)
        verifyNoInteractions(validator, findUser, findLoansByUser)
    }

    @Test
    fun refusesAnInvalidAmountBeforeLookingAnythingUp() {
        val failure = ValidationFailedException(
            Subject.CREDIT_DECISION,
            listOf(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))),
        )
        whenever(validator.validate(ANAS_DECISION_VALUES.copy(amount = 0))).doThrow(failure)

        assertThatThrownBy { decisionFor(0) }.isSameAs(failure)
        verifyNoInteractions(findUser, findLoansByUser)
    }

    @Test
    fun refusesAUserWhoIsNotRegisteredWithoutReadingLoans() {
        whenever(findUser.find(FindUser.Input(20))).thenReturn(FindUser.Output(null))

        assertThatThrownBy { decisionFor(10000) }
            .isInstanceOf(UserNotFoundException::class.java)
            .hasMessageContaining("20")
        verifyNoInteractions(findLoansByUser)
    }

    @Test
    fun approvesAUserWithNoLoansAndTellsWhoAndForHowMuch() {
        assertThat(decisionFor(10000)).isEqualTo(CreditDecision(userId = 20, amount = 10000, reasons = emptyList()))
    }

    // The amount against the credit that is left.

    @Test
    fun approvesTheWholeCreditLimitWhenNothingIsOwed() {
        assertThat(decisionFor(150_000).reasons).isEmpty()
    }

    @Test
    fun declinesOneCentOverTheCreditLimitWithTheCreditAvailable() {
        assertThat(decisionFor(150_001).reasons).containsExactly(AmountExceedsAvailableCredit(150_000))
    }

    @Test
    fun approvesAnAmountEqualToTheCreditLeft() {
        anaHasTheLoans(loan(1, installment(1, nextMonth, 50_000, NOT_PAID)))

        assertThat(decisionFor(100_000).reasons).isEmpty()
    }

    @Test
    fun declinesOneCentOverTheCreditLeft() {
        anaHasTheLoans(loan(1, installment(1, nextMonth, 50_000, NOT_PAID)))

        assertThat(decisionFor(100_001).reasons).containsExactly(AmountExceedsAvailableCredit(100_000))
    }

    @Test
    fun anInstallmentWithNoStateUsesCredit() {
        anaHasTheLoans(loan(1, installment(1, nextMonth, 50_000, null)))

        assertThat(decisionFor(100_001).reasons).containsExactly(AmountExceedsAvailableCredit(100_000))
    }

    @Test
    fun aPaidInstallmentFreesItsCredit() {
        anaHasTheLoans(loan(1, installment(1, yesterday, 50_000, PAID), installment(2, nextMonth, 20_000, NOT_PAID)))

        assertThat(decisionFor(130_000).reasons).isEmpty()
        assertThat(decisionFor(130_001).reasons).containsExactly(AmountExceedsAvailableCredit(130_000))
    }

    @Test
    fun theInterestOfAnInstallmentUsesCreditToo() {
        val withInterest = LoanInstallment(1, nextMonth, principal = 10_000, interest = 1_000, state = null)
        anaHasTheLoans(loan(1, withInterest))

        assertThat(decisionFor(139_001).reasons).containsExactly(AmountExceedsAvailableCredit(139_000))
    }

    @Test
    fun addsUpTheInstallmentsOfAllTheLoans() {
        anaHasTheLoans(
            loan(1, installment(1, yesterday, 15_000, PAID), installment(2, nextMonth, 15_000, NOT_PAID)),
            loan(2, installment(1, nextMonth, 10_000, null), installment(2, nextMonth, 10_000, null)),
        )

        assertThat(decisionFor(115_000).reasons).isEmpty()
        assertThat(decisionFor(115_001).reasons).containsExactly(AmountExceedsAvailableCredit(115_000))
    }

    @Test
    fun theCreditAvailableIsNeverBelowZero() {
        anaHasTheLoans(loan(1, installment(1, nextMonth, 160_000, null)))

        assertThat(decisionFor(100).reasons).containsExactly(AmountExceedsAvailableCredit(0))
    }

    // Overdue installments.

    @Test
    fun anInstallmentNotPaidThatWasDueYesterdayIsOverdue() {
        anaHasTheLoans(loan(1, installment(1, yesterday, 2_500, NOT_PAID)))

        assertThat(decisionFor(5_000).reasons).containsExactly(HasOverdueInstallment)
    }

    @Test
    fun anInstallmentNotPaidThatIsDueTodayIsNotOverdueYet() {
        anaHasTheLoans(loan(1, installment(1, today, 2_500, NOT_PAID)))

        assertThat(decisionFor(5_000).reasons).isEmpty()
    }

    @Test
    fun anInstallmentNotPaidThatIsDueInTheFutureIsNotOverdue() {
        anaHasTheLoans(loan(1, installment(1, nextMonth, 2_500, NOT_PAID)))

        assertThat(decisionFor(5_000).reasons).isEmpty()
    }

    @Test
    fun aPaidInstallmentOfThePastIsNotOverdue() {
        anaHasTheLoans(loan(1, installment(1, yesterday, 2_500, PAID)))

        assertThat(decisionFor(5_000).reasons).isEmpty()
    }

    @Test
    fun anInstallmentWithNoStateOfThePastIsNotOverdue() {
        anaHasTheLoans(loan(1, installment(1, yesterday, 2_500, null)))

        assertThat(decisionFor(5_000).reasons).isEmpty()
    }

    @Test
    fun anOverdueInstallmentOfAnyLoanDeclines() {
        anaHasTheLoans(
            loan(1, installment(1, nextMonth, 2_500, NOT_PAID)),
            loan(2, installment(1, nextMonth, 2_500, null), installment(2, yesterday, 2_500, NOT_PAID)),
        )

        assertThat(decisionFor(5_000).reasons).containsExactly(HasOverdueInstallment)
    }

    // Active loans.

    @Test
    fun aUserWithTwoActiveLoansCanTakeAThird() {
        anaHasTheLoans(loan(1, installment(1, nextMonth, 100, PAID)), loan(2, installment(1, nextMonth, 100, PAID)))

        assertThat(decisionFor(5_000).reasons).isEmpty()
    }

    @Test
    fun aUserWithThreeActiveLoansIsDeclinedTheFourth() {
        anaHasTheLoans(
            loan(1, installment(1, nextMonth, 100, PAID)),
            loan(2, installment(1, nextMonth, 100, PAID)),
            loan(3, installment(1, nextMonth, 100, PAID)),
        )

        assertThat(decisionFor(5_000).reasons).containsExactly(TooManyActiveLoans(3))
    }

    // Every reason at once.

    @Test
    fun listsEveryReasonThatAppliesInTheOrderOfTheRules() {
        anaHasTheLoans(
            loan(1, installment(1, yesterday, 50_000, NOT_PAID), installment(2, nextMonth, 50_000, NOT_PAID)),
            loan(2, installment(1, nextMonth, 50_000, NOT_PAID)),
            loan(3, installment(1, nextMonth, 0, null)),
        )

        assertThat(decisionFor(5_000).reasons)
            .containsExactly(AmountExceedsAvailableCredit(0), HasOverdueInstallment, TooManyActiveLoans(3))
    }

    // Log.

    @Test
    fun logsAnApprovalAtInfo() {
        decisionFor(10000)

        assertThat(log.lines()).containsExactly("INFO Credit decision for user 20: APPROVED")
    }

    @Test
    fun logsADeclineAtWarnWithItsReasonsAndNoMoney() {
        anaHasTheLoans(loan(1, installment(1, yesterday, 150_000, NOT_PAID)))

        decisionFor(10000)

        assertThat(log.lines()).containsExactly(
            "WARN Credit decision for user 20: DECLINED (AmountExceedsAvailableCredit, HasOverdueInstallment)",
        )
    }

    @Test
    fun logsNothingWhenItRefusesTheRequest() {
        whenever(findUser.find(FindUser.Input(20))).thenReturn(FindUser.Output(null))

        assertThatThrownBy { decisionFor(10000) }.isInstanceOf(UserNotFoundException::class.java)

        assertThat(log.lines()).isEmpty()
    }
}
