package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.QuoteAdapter
import com.javiermediavillavegas.loanapp.controller.validator.QuoteQueryValidator
import com.javiermediavillavegas.loanapp.domain.exception.AmountNotAllowedForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.LoanQuote
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.QuoteInstallment
import com.javiermediavillavegas.loanapp.domain.services.inports.QuoteLoan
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
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.assertj.MockMvcTester

/**
 * Slice test (web layer only) of `GET /v1/quotes`, with the use case mocked: what is answered for every row of the
 * answers table of the design, and that anyone can ask.
 */
@WebMvcTest(QuoteLoanController::class)
@Import(QuoteQueryValidator::class, QuoteAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class QuoteLoanControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var quoteLoan: QuoteLoan

    private fun date(text: String) = LocalDate.parse(text)

    private val months3 = LoanQuote(
        amount = 30000,
        planCode = "MONTHS_3",
        frequency = PlanFrequency.MONTHLY,
        aprBasisPoints = 0,
        startDate = date("2026-03-20"),
        installments = listOf(
            QuoteInstallment(1, date("2026-04-30"), 10000, 0),
            QuoteInstallment(2, date("2026-05-31"), 10000, 0),
            QuoteInstallment(3, date("2026-06-30"), 10000, 0),
        ),
        postponedFrom = date("2026-03-31"),
    )

    private fun get(query: String) = mvc.get().uri("/loan-app/v1/quotes$query").contextPath("/loan-app")

    private fun useCaseAnswers(input: QuoteLoan.Input, quote: LoanQuote) {
        whenever(quoteLoan.quote(input)).thenReturn(QuoteLoan.Output(quote))
    }

    @Test
    fun answersTheScheduleWithItsTotalsAndTheNoticeOfAPostponedFirstInstallment() {
        useCaseAnswers(QuoteLoan.Input("MONTHS_3", 30000, date("2026-03-20")), months3)

        assertThat(get("?amount=30000&plan=MONTHS_3&startDate=2026-03-20")).hasStatusOk().bodyJson()
            .isStrictlyEqualTo(
                """
                {
                  "amount": 30000, "plan": "MONTHS_3", "frequency": "MONTHLY", "aprBasisPoints": 0,
                  "startDate": "2026-03-20",
                  "installments": [
                    { "number": 1, "dueDate": "2026-04-30", "principal": 10000, "interest": 0, "total": 10000 },
                    { "number": 2, "dueDate": "2026-05-31", "principal": 10000, "interest": 0, "total": 10000 },
                    { "number": 3, "dueDate": "2026-06-30", "principal": 10000, "interest": 0, "total": 10000 }
                  ],
                  "totalInterest": 0,
                  "totalToPay": 30000,
                  "notices": [
                    { "code": "FIRST_INSTALLMENT_POSTPONED",
                      "params": { "dueDate": "2026-04-30", "postponedFrom": "2026-03-31" },
                      "message": "Your first payment is due on April 30, 2026 and not on March 31, 2026, because it is a policy of the company not to charge the first installment in the current month if there are less than 15 days left in the month." }
                  ]
                }
                """.trimIndent()
            )
    }

    @Test
    fun withoutPostponementTheNoticesAreAnEmptyArray() {
        useCaseAnswers(QuoteLoan.Input("MONTHS_3", 30000, date("2026-03-10")), months3.copy(postponedFrom = null))

        assertThat(get("?amount=30000&plan=MONTHS_3&startDate=2026-03-10")).hasStatusOk()
            .bodyJson().extractingPath("\$.notices").isEqualTo(emptyList<Any>())
    }

    @Test
    fun passesWhatWasAskedToTheUseCase() {
        useCaseAnswers(QuoteLoan.Input("MONTHS_3", 30000, date("2026-03-20")), months3)

        mvc.perform(get("?amount=30000&plan=MONTHS_3&startDate=2026-03-20"))

        verify(quoteLoan).quote(QuoteLoan.Input("MONTHS_3", 30000, date("2026-03-20")))
    }

    @Test
    fun withoutAStartDateItPassesNoneAndTheUseCaseDecidesToday() {
        useCaseAnswers(QuoteLoan.Input("MONTHS_3", 30000, null), months3)

        assertThat(get("?amount=30000&plan=MONTHS_3")).hasStatusOk()

        verify(quoteLoan).quote(QuoteLoan.Input("MONTHS_3", 30000, null))
    }

    @Test
    fun anyoneCanAskWithoutAnyHeader() {
        useCaseAnswers(QuoteLoan.Input("MONTHS_3", 30000, null), months3)

        assertThat(get("?amount=30000&plan=MONTHS_3")).hasStatusOk()
    }

    @Test
    fun aUserHeaderThatComesIsIgnoredEvenIfItIsNotANumber() {
        useCaseAnswers(QuoteLoan.Input("MONTHS_3", 30000, null), months3)

        assertThat(get("?amount=30000&plan=MONTHS_3").header("Requesting-User-Id", "not-a-number")).hasStatusOk()
    }

    @Test
    fun whatIsMissingOrUnreadableIsReportedAtOnceAndNothingIsQuoted() {
        assertThat(get("?amount=abc&startDate=tomorrow")).hasStatus(400).bodyJson().isStrictlyEqualTo(
            """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Please correct 3 fields.",
              "code": "VALIDATION_FAILED",
              "errors": [
                { "field": "amount", "code": "NOT_A_NUMBER", "message": "The purchase amount must be a number." },
                { "field": "plan", "code": "REQUIRED", "message": "Enter the payment plan." },
                { "field": "startDate", "code": "INVALID", "message": "Choose a valid start date." }
              ]
            }
            """.trimIndent()
        )
        verifyNoInteractions(quoteLoan)
    }

    @Test
    fun aMissingAmountSaysToEnterIt() {
        assertThat(get("?plan=MONTHS_3")).hasStatus(400).bodyJson()
            .extractingPath("\$.errors[0].message").isEqualTo("Enter the purchase amount.")
    }

    @Test
    fun valuesThatBreakTheRulesOfTheDomainAreAlsoAnswered400WithTheirSentences() {
        val violations = listOf(
            DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0)),
            DomainViolation("startDate", ViolationRule.NOT_IN_THE_PAST),
        )
        whenever(quoteLoan.quote(QuoteLoan.Input("MONTHS_3", 0, date("2026-01-01"))))
            .doThrow(ValidationFailedException(Subject.QUOTE, violations))

        assertThat(get("?amount=0&plan=MONTHS_3&startDate=2026-01-01")).hasStatus(400).bodyJson().isStrictlyEqualTo(
            """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Please correct 2 fields.",
              "code": "VALIDATION_FAILED",
              "errors": [
                { "field": "amount", "code": "NOT_GREATER_THAN", "params": { "limit": 0 },
                  "message": "The purchase amount must be greater than ${'$'}0.00." },
                { "field": "startDate", "code": "NOT_IN_THE_PAST", "message": "The start date cannot be in the past." }
              ]
            }
            """.trimIndent()
        )
    }

    @Test
    fun aCodeThatNoPlanHasIsAnswered404() {
        whenever(quoteLoan.quote(QuoteLoan.Input("NOPE", 30000, null))).doThrow(PaymentPlanCodeNotFoundException("NOPE"))

        assertThat(get("?amount=30000&plan=NOPE")).hasStatus(404).bodyJson()
            .extractingPath("\$.code").isEqualTo("PLAN_NOT_FOUND")
    }

    @Test
    fun aRetiredPlanIsAnswered422() {
        whenever(quoteLoan.quote(QuoteLoan.Input("MONTHS_3", 30000, null))).doThrow(PaymentPlanRetiredException("MONTHS_3"))

        assertThat(get("?amount=30000&plan=MONTHS_3")).hasStatus(422).bodyJson()
            .extractingPath("\$.code").isEqualTo("PLAN_RETIRED")
    }

    @Test
    fun anAmountOutsideTheLimitsIsAnswered422WithTheLimitsInCents() {
        whenever(quoteLoan.quote(QuoteLoan.Input("PAY_IN_4", 4999, null)))
            .doThrow(AmountNotAllowedForPlanException("PAY_IN_4", 5000, 100000))

        assertThat(get("?amount=4999&plan=PAY_IN_4")).hasStatus(422).bodyJson()
            .extractingPath("\$.params").isEqualTo(mapOf("minAmount" to 5000, "maxAmount" to 100000))
    }

    @Test
    fun anAmountTooSmallToSplitIsAnswered422() {
        whenever(quoteLoan.quote(QuoteLoan.Input("PAY_IN_4", 6, null))).doThrow(AmountTooSmallForPlanException("PAY_IN_4"))

        assertThat(get("?amount=6&plan=PAY_IN_4")).hasStatus(422).bodyJson()
            .extractingPath("\$.code").isEqualTo("AMOUNT_TOO_SMALL_FOR_PLAN")
    }
}
