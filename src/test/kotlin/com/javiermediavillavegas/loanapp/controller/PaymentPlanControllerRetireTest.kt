package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.PaymentPlanAdapter
import com.javiermediavillavegas.loanapp.controller.validator.RetirePaymentPlanRequestValidator
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.RetirePaymentPlan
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
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.assertj.MockMvcTester

/**
 * Slice test (web layer only) of `PATCH /v1/payment-plans/{planId}`, with the use case mocked: the only change the API
 * allows is to retire a plan, and only an operator can (the spec's "Retiring" examples).
 */
@WebMvcTest(RetirePaymentPlanController::class)
@Import(RetirePaymentPlanRequestValidator::class, PaymentPlanAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class PaymentPlanControllerRetireTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var retirePaymentPlan: RetirePaymentPlan

    private val retiredPlan = PaymentPlan(
        1, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.RETIRED,
        Instant.parse("2026-12-14T10:15:30Z"),
    )

    private fun patch(
        path: String = "/loan-app/v1/payment-plans/1",
        body: String? = """{ "status": "RETIRED" }""",
        userId: String? = "1",
    ) = mvc.patch().uri(path).contextPath("/loan-app").contentType(MediaType.APPLICATION_JSON).let { request ->
        val withBody = if (body != null) request.content(body) else request
        if (userId != null) withBody.header("Requesting-User-Id", userId) else withBody
    }

    private fun fieldError(field: String, code: String, message: String) =
        listOf(mapOf("field" to field, "code" to code, "message" to message))

    private fun fieldError(field: String, code: String, message: String, params: Map<String, Any>) =
        listOf(mapOf("field" to field, "code" to code, "params" to params, "message" to message))

    @Test
    fun retiresThePlanAndAnswers200WithItRetired() {
        whenever(retirePaymentPlan.retire(RetirePaymentPlan.Input(1, 1))).thenReturn(RetirePaymentPlan.Output(retiredPlan))

        assertThat(patch()).hasStatusOk().bodyJson().isStrictlyEqualTo(
            """
            { "id": 1, "code": "PAY_IN_4", "name": "Pay in 4", "installments": 4, "frequency": "BIWEEKLY",
              "aprBasisPoints": 0, "minAmount": 5000, "maxAmount": 100000, "status": "RETIRED",
              "createdAt": "2026-12-14T10:15:30Z" }
            """.trimIndent()
        )
    }

    @Test
    fun passesTheOperatorAndThePlanIdToTheUseCase() {
        whenever(retirePaymentPlan.retire(RetirePaymentPlan.Input(1, 1))).thenReturn(RetirePaymentPlan.Output(retiredPlan))

        mvc.perform(patch())

        verify(retirePaymentPlan).retire(RetirePaymentPlan.Input(1, 1))
    }

    @Test
    fun answers403WhenTheDomainSaysTheCallerIsNotAnOperator() {
        whenever(retirePaymentPlan.retire(RetirePaymentPlan.Input(7, 1))).doThrow(ForbiddenException())

        assertThat(patch(userId = "7")).hasStatus(403).bodyJson().extractingPath("\$.code").isEqualTo("FORBIDDEN")
    }

    @Test
    fun answers404WhenNoPlanHasThatId() {
        whenever(retirePaymentPlan.retire(RetirePaymentPlan.Input(1, 99))).doThrow(PaymentPlanNotFoundException(99))

        assertThat(patch(path = "/loan-app/v1/payment-plans/99")).hasStatus(404).bodyJson()
            .extractingPath("\$.code").isEqualTo("PLAN_NOT_FOUND")
    }

    @Test
    fun answers409WhenThePlanIsAlreadyRetired() {
        whenever(retirePaymentPlan.retire(RetirePaymentPlan.Input(1, 1))).doThrow(PaymentPlanAlreadyRetiredException(1))

        assertThat(patch()).hasStatus(409).bodyJson().isStrictlyEqualTo(
            """
            { "title": "Conflict", "status": 409, "detail": "This plan is already retired.",
              "code": "PLAN_ALREADY_RETIRED" }
            """.trimIndent()
        )
    }

    // a request that cannot be read: the domain is never called

    @Test
    fun rejectsAStatusOtherThanRetiredAndAsksNothing() {
        assertThat(patch(body = """{ "status": "ACTIVE" }""")).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(fieldError("status", "NOT_ALLOWED", "Choose a valid plan status.", mapOf("allowed" to listOf("RETIRED"))))
        verifyNoInteractions(retirePaymentPlan)
    }

    @Test
    fun theStatusIsWrittenInCapitals() {
        assertThat(patch(body = """{ "status": "retired" }""")).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(fieldError("status", "NOT_ALLOWED", "Choose a valid plan status.", mapOf("allowed" to listOf("RETIRED"))))
    }

    @Test
    fun reportsAMissingStatusAsRequired() {
        assertThat(patch(body = "{}")).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(fieldError("status", "REQUIRED", "Enter the plan status."))
        verifyNoInteractions(retirePaymentPlan)
    }

    @Test
    fun aStatusThatIsExplicitlyNullIsMissingToo() {
        assertThat(patch(body = """{ "status": null }""")).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(fieldError("status", "REQUIRED", "Enter the plan status."))
    }

    @Test
    fun reportsAMissingBody() {
        assertThat(patch(body = null)).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(fieldError("<body>", "REQUIRED", "We could not read your request. Please try again."))
        verifyNoInteractions(retirePaymentPlan)
    }

    @Test
    fun reportsAMissingOperatorHeader() {
        assertThat(patch(userId = null)).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(fieldError("Requesting-User-Id", "REQUIRED", "We could not tell who you are. Please sign in again."))
        verifyNoInteractions(retirePaymentPlan)
    }

    @Test
    fun reportsAnOperatorHeaderThatIsNotANumber() {
        assertThat(patch(userId = "abc")).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(fieldError("Requesting-User-Id", "NOT_A_NUMBER", "We could not tell who you are. Please sign in again."))
        verifyNoInteractions(retirePaymentPlan)
    }

    @Test
    fun reportsAPlanIdThatIsNotANumber() {
        assertThat(patch(path = "/loan-app/v1/payment-plans/abc")).hasStatus(400).bodyJson().extractingPath("\$.errors")
            .isEqualTo(fieldError("planId", "NOT_A_NUMBER", "The plan must be a number."))
        verifyNoInteractions(retirePaymentPlan)
    }
}
