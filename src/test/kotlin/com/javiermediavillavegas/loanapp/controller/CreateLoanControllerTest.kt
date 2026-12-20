package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.LoanAdapter
import com.javiermediavillavegas.loanapp.controller.validator.CreateLoanRequestValidator
import com.javiermediavillavegas.loanapp.domain.exception.AmountNotAllowedForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.CreditDeclinedException
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.ANAS_LOAN
import com.javiermediavillavegas.loanapp.domain.model.ANAS_VALUES
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import com.javiermediavillavegas.loanapp.domain.services.inports.CreateLoan
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.assertj.MockMvcTester

/** Slice test (web layer only) of `POST /v1/users/{userId}/loans`, with the use case mocked. */
@WebMvcTest(CreateLoanController::class)
@Import(CreateLoanRequestValidator::class, LoanAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class CreateLoanControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var createLoan: CreateLoan

    private val input = CreateLoan.Input(requestingUserId = 20, userId = 20, values = ANAS_VALUES, idempotencyKey = "k-1")
    private val body = """{ "merchantId": 1, "amount": 10000, "plan": "PAY_IN_4" }"""

    private fun post(
        path: String = "/loan-app/v1/users/20/loans",
        content: String? = body,
        userId: String? = "20",
        key: String? = "k-1",
    ) = mvc.post().uri(path).contextPath("/loan-app").contentType(MediaType.APPLICATION_JSON)
        .let { request -> if (content != null) request.content(content) else request }
        .let { request -> if (userId != null) request.header("Requesting-User-Id", userId) else request }
        .let { request -> if (key != null) request.header("Idempotency-Key", key) else request }

    private fun errorsOf(request: org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder) =
        assertThat(request).hasStatus(400).bodyJson().extractingPath("\$.errors")

    private fun problem(status: Int, title: String, detail: String, code: String) =
        """{ "title": "$title", "status": $status, "detail": "$detail", "code": "$code" }"""

    @Test
    fun createsTheLoanAndAnswers201WithItsLocationAndTheDocumentedBody() {
        whenever(createLoan.create(input)).thenReturn(CreateLoan.Output(ANAS_LOAN))

        val result = mvc.perform(post())

        assertThat(result).hasStatus(201)
        assertThat(result).headers().hasValue("Location", "/loan-app/v1/users/20/loans/1")
        assertThat(result).bodyJson().isStrictlyEqualTo(
            """
            {
              "id": 1, "userId": 20, "merchantId": 1, "amount": 20000, "startDate": "2026-12-18",
              "plan": "MONTHS_2", "frequency": "MONTHLY", "aprBasisPoints": 1500, "status": "ACTIVE",
              "installments": [
                { "number": 1, "dueDate": "2027-01-31", "principal": 9692, "interest": 750, "total": 10442, "state": null },
                { "number": 2, "dueDate": "2027-02-28", "principal": 9813, "interest": 629, "total": 10442, "state": null }
              ],
              "totalInterest": 1379, "totalToPay": 20884, "createdAt": "2026-12-18T10:15:30Z"
            }
            """.trimIndent(),
        )
        verify(createLoan).create(input)
    }

    @Test
    fun passesTheStartDateToTheUseCase() {
        val withDate = input.copy(values = ANAS_VALUES.copy(startDate = LocalDate.of(2027, 1, 5)))
        whenever(createLoan.create(withDate)).thenReturn(CreateLoan.Output(ANAS_LOAN))

        val result = mvc.perform(post(content = """{ "merchantId": 1, "amount": 10000, "plan": "PAY_IN_4", "startDate": "2027-01-05" }"""))

        assertThat(result).hasStatus(201)
        verify(createLoan).create(withDate)
    }

    @Test
    fun passesTheUserOfThePathAndTheRequestingUserApart() {
        whenever(createLoan.create(input.copy(requestingUserId = 30))).doThrow(ForbiddenException())

        assertThat(post(userId = "30")).hasStatus(403).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson()
            .isStrictlyEqualTo(problem(403, "Forbidden", "You do not have permission to do this.", "FORBIDDEN"))
    }

    @Test
    fun reportsEveryMissingFieldAtOnce() {
        errorsOf(post(content = "{}")).isEqualTo(
            listOf(
                mapOf("field" to "merchantId", "code" to "REQUIRED", "message" to "Choose a merchant."),
                mapOf("field" to "amount", "code" to "REQUIRED", "message" to "Enter the purchase amount."),
                mapOf("field" to "plan", "code" to "REQUIRED", "message" to "Enter the payment plan."),
            ),
        )
        verifyNoInteractions(createLoan)
    }

    @Test
    fun reportsAnAmountWithDecimalsAsNotANumber() {
        errorsOf(post(content = """{ "merchantId": 1, "amount": 10.5, "plan": "PAY_IN_4" }""")).isEqualTo(
            listOf(mapOf("field" to "amount", "code" to "INVALID", "message" to "The purchase amount must be a number.")),
        )
    }

    @Test
    fun reportsAnAmountThatIsText() {
        errorsOf(post(content = """{ "merchantId": 1, "amount": "ten", "plan": "PAY_IN_4" }""")).isEqualTo(
            listOf(mapOf("field" to "amount", "code" to "INVALID", "message" to "The purchase amount must be a number.")),
        )
    }

    @Test
    fun reportsAStartDateThatIsNotADate() {
        errorsOf(post(content = """{ "merchantId": 1, "amount": 10000, "plan": "PAY_IN_4", "startDate": "soon" }""")).isEqualTo(
            listOf(mapOf("field" to "startDate", "code" to "INVALID", "message" to "Choose a valid start date.")),
        )
    }

    @Test
    fun reportsAMissingBody() {
        errorsOf(post(content = null)).isEqualTo(
            listOf(
                mapOf("field" to "<body>", "code" to "REQUIRED", "message" to "We could not read your request. Please try again."),
            ),
        )
    }

    @Test
    fun reportsAMissingRequestKey() {
        errorsOf(post(key = null)).isEqualTo(
            listOf(mapOf("field" to "Idempotency-Key", "code" to "REQUIRED", "message" to "Send a request key.")),
        )
        verifyNoInteractions(createLoan)
    }

    @Test
    fun reportsAMissingUserHeader() {
        errorsOf(post(userId = null)).isEqualTo(
            listOf(
                mapOf(
                    "field" to "Requesting-User-Id",
                    "code" to "REQUIRED",
                    "message" to "We could not tell who you are. Please sign in again.",
                ),
            ),
        )
    }

    @Test
    fun callsTheUserOfAPathThatIsNotANumberTheUser() {
        errorsOf(post(path = "/loan-app/v1/users/abc/loans")).isEqualTo(
            listOf(mapOf("field" to "userId", "code" to "NOT_A_NUMBER", "message" to "The user must be a number.")),
        )
        verifyNoInteractions(createLoan)
    }

    @Test
    fun answersTheViolationsTheDomainFoundInTheWordsOfALoan() {
        val violations = listOf(
            DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0)),
            DomainViolation("startDate", ViolationRule.NOT_IN_THE_PAST),
        )
        whenever(createLoan.create(input)).doThrow(ValidationFailedException(Subject.LOAN, violations))

        errorsOf(post()).isEqualTo(
            listOf(
                mapOf(
                    "field" to "amount",
                    "code" to "NOT_GREATER_THAN",
                    "params" to mapOf("limit" to 0),
                    "message" to "The purchase amount must be greater than ${'$'}0.00.",
                ),
                mapOf("field" to "startDate", "code" to "NOT_IN_THE_PAST", "message" to "The start date cannot be in the past."),
            ),
        )
    }

    @Test
    fun answers404WhenTheUserIsNotRegistered() {
        whenever(createLoan.create(input)).doThrow(UserNotFoundException(20))

        assertThat(post()).hasStatus(404).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson()
            .isStrictlyEqualTo(problem(404, "Not Found", "We could not find that user.", "USER_NOT_FOUND"))
    }

    @Test
    fun answers404WhenTheMerchantDoesNotExist() {
        whenever(createLoan.create(input)).doThrow(MerchantNotFoundException(1))

        assertThat(post()).hasStatus(404).bodyJson()
            .isStrictlyEqualTo(problem(404, "Not Found", "We could not find that merchant.", "MERCHANT_NOT_FOUND"))
    }

    @Test
    fun answers404WhenNoPlanHasTheCode() {
        whenever(createLoan.create(input)).doThrow(PaymentPlanCodeNotFoundException("PAY_IN_4"))

        assertThat(post()).hasStatus(404).bodyJson()
            .isStrictlyEqualTo(problem(404, "Not Found", "We could not find that payment plan.", "PLAN_NOT_FOUND"))
    }

    @Test
    fun answers409WhenTheOperationWasAlreadyPerformed() {
        whenever(createLoan.create(input)).doThrow(OperationAlreadyPerformedException())

        assertThat(post()).hasStatus(409).bodyJson().isStrictlyEqualTo(
            problem(409, "Conflict", "The operation has already been performed.", "OPERATION_ALREADY_PERFORMED"),
        )
    }

    @Test
    fun answers422WhenThePlanIsRetired() {
        whenever(createLoan.create(input)).doThrow(PaymentPlanRetiredException("PAY_IN_4"))

        assertThat(post()).hasStatus(422).bodyJson().isStrictlyEqualTo(
            problem(422, "Unprocessable Content", "This plan is not offered any more.", "PLAN_RETIRED"),
        )
    }

    @Test
    fun answers422WhenTheAmountIsOutsideTheLimitsOfThePlan() {
        whenever(createLoan.create(input)).doThrow(AmountNotAllowedForPlanException("PAY_IN_4", 5000, 100000))

        assertThat(post()).hasStatus(422).bodyJson().extractingPath("\$.detail")
            .isEqualTo("This plan accepts purchases from ${'$'}50.00 to ${'$'}1,000.00.")
    }

    @Test
    fun answers422WhenThePurchaseIsTooSmallToSplit() {
        whenever(createLoan.create(input)).doThrow(AmountTooSmallForPlanException("PAY_IN_4"))

        assertThat(post()).hasStatus(422).bodyJson().isStrictlyEqualTo(
            problem(422, "Unprocessable Content", "The purchase is too small to split with this plan.", "AMOUNT_TOO_SMALL_FOR_PLAN"),
        )
    }

    @Test
    fun answers422WithEveryReasonWhenTheCreditDecisionDeclinesTheLoan() {
        val reasons = listOf(CreditDeclineReason.HasOverdueInstallment, CreditDeclineReason.TooManyActiveLoans(3))
        whenever(createLoan.create(input)).doThrow(CreditDeclinedException(20, reasons))

        assertThat(post()).hasStatus(422).bodyJson().isStrictlyEqualTo(
            """
            { "title": "Unprocessable Content", "status": 422, "code": "CREDIT_DECLINED",
              "detail": "The loan was not approved. You have an installment that is overdue. You already have 3 active loans, the most allowed.",
              "reasons": [
                { "code": "HAS_OVERDUE_INSTALLMENT", "message": "You have an installment that is overdue." },
                { "code": "TOO_MANY_ACTIVE_LOANS", "params": { "maxActiveLoans": 3 },
                  "message": "You already have 3 active loans, the most allowed." }
              ] }
            """.trimIndent(),
        )
    }
}
