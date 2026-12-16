package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.PaymentPlanAdapter
import com.javiermediavillavegas.loanapp.controller.validator.ListPaymentPlansQueryValidator
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.ListPaymentPlans
import java.time.Instant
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
 * Slice test (web layer only) of `GET /v1/payment-plans`, with the use case mocked: the active plans are public, the
 * retired ones are for operators, and the amount filters (the spec's "Reading" examples).
 */
@WebMvcTest(ListPaymentPlansController::class)
@Import(ListPaymentPlansQueryValidator::class, PaymentPlanAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class PaymentPlanControllerListTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var listPaymentPlans: ListPaymentPlans

    private val createdAt = Instant.parse("2026-12-14T10:15:30Z")
    private val payIn4 = PaymentPlan(1, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE, createdAt)
    private val months3 = PaymentPlan(2, "MONTHS_3", "3 months", 3, PlanFrequency.MONTHLY, 0, 10000, 200000, PlanStatus.ACTIVE, createdAt)

    private fun get(query: String = "", userId: String? = null) =
        mvc.get().uri("/loan-app/v1/payment-plans$query").contextPath("/loan-app").let {
            if (userId != null) it.header("Requesting-User-Id", userId) else it
        }

    private fun useCaseAnswers(input: ListPaymentPlans.Input, vararg plans: PaymentPlan) {
        whenever(listPaymentPlans.list(input)).thenReturn(ListPaymentPlans.Output(plans.toList()))
    }

    @Test
    fun answersThePlansAsAnArrayInTheOrderOfTheUseCase() {
        useCaseAnswers(ListPaymentPlans.Input(null, false, null), months3, payIn4)

        assertThat(get()).hasStatusOk().bodyJson().isStrictlyEqualTo(
            """
            [
              { "id": 2, "code": "MONTHS_3", "name": "3 months", "installments": 3, "frequency": "MONTHLY",
                "aprBasisPoints": 0, "minAmount": 10000, "maxAmount": 200000, "status": "ACTIVE",
                "createdAt": "2026-12-14T10:15:30Z" },
              { "id": 1, "code": "PAY_IN_4", "name": "Pay in 4", "installments": 4, "frequency": "BIWEEKLY",
                "aprBasisPoints": 0, "minAmount": 5000, "maxAmount": 100000, "status": "ACTIVE",
                "createdAt": "2026-12-14T10:15:30Z" }
            ]
            """.trimIndent()
        )
    }

    @Test
    fun answersAnEmptyArrayWhenThereAreNoPlans() {
        useCaseAnswers(ListPaymentPlans.Input(null, false, null))

        assertThat(get()).hasStatusOk().bodyJson().isStrictlyEqualTo("[]")
    }

    @Test
    fun withNothingAskedItListsTheActivePlansForAnAnonymousCaller() {
        useCaseAnswers(ListPaymentPlans.Input(null, false, null))

        mvc.perform(get())

        verify(listPaymentPlans).list(ListPaymentPlans.Input(null, false, null))
    }

    @Test
    fun statusActiveIsTheSameAsNothing() {
        useCaseAnswers(ListPaymentPlans.Input(null, false, null))

        mvc.perform(get("?status=ACTIVE"))

        verify(listPaymentPlans).list(ListPaymentPlans.Input(null, false, null))
    }

    @Test
    fun passesTheAmountToTheUseCase() {
        useCaseAnswers(ListPaymentPlans.Input(null, false, 15000), months3, payIn4)

        mvc.perform(get("?amount=15000"))

        verify(listPaymentPlans).list(ListPaymentPlans.Input(null, false, 15000))
    }

    @Test
    fun statusAllWithAnOperatorAsksForTheRetiredPlansToo() {
        useCaseAnswers(ListPaymentPlans.Input(1, true, null), months3, payIn4)

        assertThat(get("?status=ALL", userId = "1")).hasStatusOk()

        verify(listPaymentPlans).list(ListPaymentPlans.Input(1, true, null))
    }

    @Test
    fun statusAllAndAnAmountCanBeUsedTogether() {
        useCaseAnswers(ListPaymentPlans.Input(1, true, 15000), months3)

        mvc.perform(get("?status=ALL&amount=15000", userId = "1"))

        verify(listPaymentPlans).list(ListPaymentPlans.Input(1, true, 15000))
    }

    @Test
    fun passesTheOperatorIdAlsoWhenTheRetiredPlansAreNotAsked() {
        useCaseAnswers(ListPaymentPlans.Input(7, false, null))

        mvc.perform(get(userId = "7"))

        verify(listPaymentPlans).list(ListPaymentPlans.Input(7, false, null))
    }

    @Test
    fun statusAllWithoutTheOperatorHeaderIsRejectedAndAsksNothing() {
        assertThat(get("?status=ALL")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "Requesting-User-Id", "code" to "REQUIRED", "message" to "We could not tell who you are. Please sign in again."))
        )
        verifyNoInteractions(listPaymentPlans)
    }

    @Test
    fun answers403WhenTheDomainSaysTheCallerIsNotAnOperator() {
        whenever(listPaymentPlans.list(ListPaymentPlans.Input(7, true, null))).doThrow(ForbiddenException())

        assertThat(get("?status=ALL", userId = "7")).hasStatus(403).bodyJson()
            .extractingPath("\$.code").isEqualTo("FORBIDDEN")
    }

    @Test
    fun anUnknownStatusIsRejectedAndAsksNothing() {
        assertThat(get("?status=DONE")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "status", "code" to "NOT_ALLOWED", "params" to mapOf("allowed" to listOf("ACTIVE", "ALL")), "message" to "Choose a valid plan status."))
        )
        verifyNoInteractions(listPaymentPlans)
    }

    @Test
    fun theStatusIsWrittenInCapitals() {
        assertThat(get("?status=all", userId = "1")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "status", "code" to "NOT_ALLOWED", "params" to mapOf("allowed" to listOf("ACTIVE", "ALL")), "message" to "Choose a valid plan status."))
        )
    }

    @Test
    fun anAmountThatIsNotANumberIsRejectedAndAsksNothing() {
        assertThat(get("?amount=abc")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "amount", "code" to "NOT_A_NUMBER", "message" to "The purchase amount must be a number."))
        )
        verifyNoInteractions(listPaymentPlans)
    }

    @Test
    fun anAmountThatBreaksTheDomainRuleIsAnsweredAsTheDomainSaysIt() {
        val violations = listOf(DomainViolation("amount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0)))
        whenever(listPaymentPlans.list(ListPaymentPlans.Input(null, false, 0))).doThrow(ValidationFailedException(Subject.PAYMENT_PLAN, violations))

        assertThat(get("?amount=0")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "amount", "code" to "NOT_GREATER_THAN", "params" to mapOf("limit" to 0), "message" to "The purchase amount must be greater than $0.00."))
        )
    }

    @Test
    fun anOperatorHeaderThatIsNotANumberIsRejectedAndAsksNothing() {
        assertThat(get(userId = "abc")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "Requesting-User-Id", "code" to "NOT_A_NUMBER", "message" to "We could not tell who you are. Please sign in again."))
        )
        verifyNoInteractions(listPaymentPlans)
    }
}
