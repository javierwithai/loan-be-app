package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.authorization.UserAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.CreditDeclinedException
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.model.ANAS_NEW_LOAN
import com.javiermediavillavegas.loanapp.domain.model.ANAS_QUOTE
import com.javiermediavillavegas.loanapp.domain.model.ANAS_VALUES
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import com.javiermediavillavegas.loanapp.domain.model.CreditDecision
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionValues
import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.NOW
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.inports.CreateLoan
import com.javiermediavillavegas.loanapp.domain.services.inports.DecideCredit
import com.javiermediavillavegas.loanapp.domain.services.inports.QuoteLoan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveLoan
import com.javiermediavillavegas.loanapp.domain.validators.LoanValidator
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of [CreateLoanService], with its dependencies mocked. */
@Isolated
class CreateLoanServiceTest {

    private val today = LocalDate.of(2026, 12, 18)
    private val ana = User(20, "Ana", "García", 30, "ana@example.com", 150_000, NOW)
    private val bookStore = Merchant(1, "Book Store", NOW)

    private val userAuthorization = mock<UserAuthorization>()
    private val loanValidator = mock<LoanValidator>()
    private val idempotency = mock<IdempotencyComponent>()
    private val findUser = mock<FindUser>()
    private val findMerchant = mock<FindMerchant>()
    private val quoteLoan = mock<QuoteLoan>()
    private val decideCredit = mock<DecideCredit>()
    private val saveLoan = mock<SaveLoan>()
    private val service = CreateLoanService(
        CreateLoanDependencies(
            userAuthorization,
            loanValidator,
            idempotency,
            findUser,
            findMerchant,
            quoteLoan,
            decideCredit,
            saveLoan,
            Clock.fixed(NOW, ZoneOffset.UTC),
        ),
    )
    private val log = LogCapture(CreateLoanService::class.java)

    private val decideInput = DecideCredit.Input(20, 20, CreditDecisionValues(10000))
    private val APPROVED = CreditDecision(userId = 20, amount = 10000, reasons = emptyList())

    private val input = CreateLoan.Input(
        requestingUserId = 20,
        userId = 20,
        values = ANAS_VALUES,
        idempotencyKey = "k-1",
    )

    @BeforeEach
    fun everythingExistsAndSavingWorks() {
        whenever(findUser.find(FindUser.Input(20))).thenReturn(FindUser.Output(ana))
        whenever(findMerchant.find(FindMerchant.Input(1))).thenReturn(FindMerchant.Output(bookStore))
        whenever(quoteLoan.quote(QuoteLoan.Input("PAY_IN_4", 10000, today))).thenReturn(QuoteLoan.Output(ANAS_QUOTE))
        whenever(decideCredit.decide(decideInput)).thenReturn(DecideCredit.Output(APPROVED))
        whenever(saveLoan.save(SaveLoan.Input(ANAS_NEW_LOAN))).thenReturn(SaveLoan.Output(ANAS_LOAN))
    }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    @Test
    fun checksTheCallerThenValidatesThenChecksTheKeyThenLooksUpThenQuotesThenSavesThenMarksTheKey() {
        service.create(input)

        inOrder(userAuthorization, loanValidator, idempotency, findUser, findMerchant, quoteLoan, saveLoan) {
            verify(userAuthorization).requireSelf(20, 20)
            verify(loanValidator).violations(ANAS_VALUES, today)
            verify(idempotency).violations("k-1")
            verify(idempotency).requireNotPerformed("k-1")
            verify(findUser).find(FindUser.Input(20))
            verify(findMerchant).find(FindMerchant.Input(1))
            verify(quoteLoan).quote(QuoteLoan.Input("PAY_IN_4", 10000, today))
            verify(saveLoan).save(SaveLoan.Input(ANAS_NEW_LOAN))
            verify(idempotency).markPerformed("k-1")
        }
    }

    @Test
    fun answersTheLoanThatWasSaved() {
        val output = service.create(input)

        assertThat(output.loan).isEqualTo(ANAS_LOAN)
    }

    @Test
    fun savesTheScheduleOfTheQuoteWithNoInstallmentState() {
        service.create(input)

        verify(saveLoan).save(SaveLoan.Input(ANAS_NEW_LOAN))
    }

    @Test
    fun quotesFromTheStartDateWhenThereIsOne() {
        val january5 = LocalDate.of(2027, 1, 5)
        val values = ANAS_VALUES.copy(startDate = january5)
        whenever(quoteLoan.quote(QuoteLoan.Input("PAY_IN_4", 10000, january5))).thenReturn(QuoteLoan.Output(ANAS_QUOTE))

        service.create(input.copy(values = values))

        verify(quoteLoan).quote(QuoteLoan.Input("PAY_IN_4", 10000, january5))
    }

    @Test
    fun logsTheLoanWithTheIdsAndNoAmount() {
        service.create(input)

        assertThat(log.lines()).containsExactly("INFO Loan 1 created for user 20 with merchant 1")
    }

    @Test
    fun doesNothingElseWhenTheRequestingUserIsAnotherOne() {
        whenever(userAuthorization.requireSelf(30, 20)).doThrow(ForbiddenException())

        assertThatThrownBy { service.create(input.copy(requestingUserId = 30)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(loanValidator, idempotency, findUser, findMerchant, quoteLoan, saveLoan)
        assertThat(log.lines()).isEmpty()
    }

    @Test
    fun doesNotSaveALoanWhoseValuesAreNotValid() {
        val violations = listOf(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0)))
        whenever(loanValidator.violations(ANAS_VALUES, today)).thenReturn(violations)

        val failure = catchThrowableOfType(ValidationFailedException::class.java) { service.create(input) }

        assertThat(failure.subject).isEqualTo(Subject.LOAN)
        assertThat(failure.violations).isEqualTo(violations)
        verifyNoInteractions(findUser, findMerchant, quoteLoan, saveLoan)
    }

    @Test
    fun tellsTheProblemsOfTheValuesAndOfTheKeyTogether() {
        val amountProblem = DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))
        val keyProblem = DomainViolation("idempotencyKey", ViolationRule.TOO_LONG, mapOf("max" to 64))
        whenever(loanValidator.violations(ANAS_VALUES, today)).thenReturn(listOf(amountProblem))
        whenever(idempotency.violations("k-1")).thenReturn(listOf(keyProblem))

        val failure = catchThrowableOfType(ValidationFailedException::class.java) { service.create(input) }

        assertThat(failure.violations).containsExactly(amountProblem, keyProblem)
        verifyNoInteractions(saveLoan)
    }

    @Test
    fun doesNotLookAtTheKeyWhenTheValuesAreNotValid() {
        whenever(loanValidator.violations(ANAS_VALUES, today))
            .thenReturn(listOf(DomainViolation("startDate", ViolationRule.NOT_IN_THE_PAST)))

        assertThatThrownBy { service.create(input) }.isInstanceOf(ValidationFailedException::class.java)

        verify(idempotency, never()).requireNotPerformed(any())
    }

    @Test
    fun doesNotLookUpOrSaveOrLogWhenTheKeyWasAlreadyUsed() {
        whenever(idempotency.requireNotPerformed("k-1")).doThrow(OperationAlreadyPerformedException())

        assertThatThrownBy { service.create(input) }.isInstanceOf(OperationAlreadyPerformedException::class.java)

        verifyNoInteractions(findUser, findMerchant, quoteLoan, saveLoan)
        verify(idempotency, never()).markPerformed(any())
        assertThat(log.lines()).isEmpty()
    }

    @Test
    fun doesNotLogWhenAnotherRequestMarkedTheKeyFirst() {
        whenever(idempotency.markPerformed("k-1")).doThrow(OperationAlreadyPerformedException())

        assertThatThrownBy { service.create(input) }.isInstanceOf(OperationAlreadyPerformedException::class.java)

        assertThat(log.lines()).isEmpty()
    }

    @Test
    fun refusesAUserWhoIsNotRegistered() {
        whenever(findUser.find(FindUser.Input(20))).thenReturn(FindUser.Output(null))

        assertThatThrownBy { service.create(input) }
            .isInstanceOfSatisfying(UserNotFoundException::class.java) { assertThat(it.userId).isEqualTo(20) }

        verifyNoInteractions(quoteLoan, saveLoan)
        verify(idempotency, never()).markPerformed(any())
    }

    @Test
    fun refusesAMerchantThatDoesNotExist() {
        whenever(findMerchant.find(FindMerchant.Input(1))).thenReturn(FindMerchant.Output(null))

        assertThatThrownBy { service.create(input) }
            .isInstanceOfSatisfying(MerchantNotFoundException::class.java) {
                assertThat(it.merchantId).isEqualTo(1)
            }

        verifyNoInteractions(quoteLoan, saveLoan)
        verify(idempotency, never()).markPerformed(any())
    }

    @Test
    fun doesNotSaveWhenTheQuoteRefusesThePlan() {
        whenever(quoteLoan.quote(QuoteLoan.Input("PAY_IN_4", 10000, today)))
            .doThrow(PaymentPlanCodeNotFoundException("PAY_IN_4"))

        assertThatThrownBy { service.create(input) }.isInstanceOf(PaymentPlanCodeNotFoundException::class.java)

        verifyNoInteractions(saveLoan)
        verify(idempotency, never()).markPerformed(any())
        assertThat(log.lines()).isEmpty()
    }

    // The credit decision (LOAN_APP-10): the last check, asked every time.

    private val declined = CreditDecision(
        userId = 20,
        amount = 10000,
        reasons = listOf(CreditDeclineReason.HasOverdueInstallment, CreditDeclineReason.TooManyActiveLoans(3)),
    )

    @Test
    fun asksForTheDecisionAfterTheQuoteAndBeforeSaving() {
        service.create(input)

        inOrder(quoteLoan, decideCredit, saveLoan, idempotency) {
            verify(quoteLoan).quote(QuoteLoan.Input("PAY_IN_4", 10000, today))
            verify(decideCredit).decide(DecideCredit.Input(20, 20, CreditDecisionValues(10000)))
            verify(saveLoan).save(SaveLoan.Input(ANAS_NEW_LOAN))
            verify(idempotency).markPerformed("k-1")
        }
    }

    @Test
    fun refusesALoanTheDecisionDeclinesWithEveryReason() {
        whenever(decideCredit.decide(decideInput)).thenReturn(DecideCredit.Output(declined))

        assertThatThrownBy { service.create(input) }
            .isInstanceOfSatisfying(CreditDeclinedException::class.java) {
                assertThat(it.userId).isEqualTo(20)
                assertThat(it.reasons)
                    .containsExactly(CreditDeclineReason.HasOverdueInstallment, CreditDeclineReason.TooManyActiveLoans(3))
            }
    }

    @Test
    fun savesNothingAndDoesNotUseTheKeyOfADeclinedLoan() {
        whenever(decideCredit.decide(decideInput)).thenReturn(DecideCredit.Output(declined))

        assertThatThrownBy { service.create(input) }.isInstanceOf(CreditDeclinedException::class.java)

        verifyNoInteractions(saveLoan)
        verify(idempotency, never()).markPerformed(any())
        assertThat(log.lines()).isEmpty()
    }

    @Test
    fun doesNotAskForTheDecisionWhenTheUserIsNotRegistered() {
        whenever(findUser.find(FindUser.Input(20))).thenReturn(FindUser.Output(null))

        assertThatThrownBy { service.create(input) }.isInstanceOf(UserNotFoundException::class.java)

        verifyNoInteractions(decideCredit)
    }

    @Test
    fun doesNotAskForTheDecisionWhenTheMerchantDoesNotExist() {
        whenever(findMerchant.find(FindMerchant.Input(1))).thenReturn(FindMerchant.Output(null))

        assertThatThrownBy { service.create(input) }.isInstanceOf(MerchantNotFoundException::class.java)

        verifyNoInteractions(decideCredit)
    }

    @Test
    fun doesNotAskForTheDecisionWhenTheQuoteRefusesThePlan() {
        whenever(quoteLoan.quote(QuoteLoan.Input("PAY_IN_4", 10000, today)))
            .doThrow(PaymentPlanCodeNotFoundException("PAY_IN_4"))

        assertThatThrownBy { service.create(input) }.isInstanceOf(PaymentPlanCodeNotFoundException::class.java)

        verifyNoInteractions(decideCredit)
    }

    @Test
    fun doesNotAskForTheDecisionWhenTheValuesAreNotValid() {
        whenever(loanValidator.violations(ANAS_VALUES, today))
            .thenReturn(listOf(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))))

        assertThatThrownBy { service.create(input) }.isInstanceOf(ValidationFailedException::class.java)

        verifyNoInteractions(decideCredit)
    }
}
