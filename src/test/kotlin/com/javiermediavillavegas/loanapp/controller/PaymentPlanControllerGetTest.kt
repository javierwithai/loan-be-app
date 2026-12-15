package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.PaymentPlanAdapter
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.GetPaymentPlan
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
 * Slice test (web layer only) of `GET /v1/payment-plans/{planId}`, with the use case mocked: plans are public data, so
 * anyone can read one (the spec's "Reading" examples).
 */
@WebMvcTest(GetPaymentPlanController::class)
@Import(PaymentPlanAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class PaymentPlanControllerGetTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var getPaymentPlan: GetPaymentPlan

    private val createdAt = Instant.parse("2026-12-14T10:15:30Z")
    private val plan = PaymentPlan(1, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE, createdAt)

    private val planJson = """
        { "id": 1, "code": "PAY_IN_4", "name": "Pay in 4", "installments": 4, "frequency": "BIWEEKLY",
          "aprBasisPoints": 0, "minAmount": 5000, "maxAmount": 100000, "status": "ACTIVE",
          "createdAt": "2026-12-14T10:15:30Z" }
    """.trimIndent()

    private fun get(path: String = "/loan-app/v1/payment-plans/1") = mvc.get().uri(path).contextPath("/loan-app")

    @Test
    fun answersThePlanWithTheDocumentedBodyWithoutAnyIdentityHeader() {
        whenever(getPaymentPlan.get(GetPaymentPlan.Input(1))).thenReturn(GetPaymentPlan.Output(plan))

        assertThat(get()).hasStatusOk().bodyJson().isStrictlyEqualTo(planJson)
    }

    @Test
    fun asksTheUseCaseForTheIdInThePath() {
        whenever(getPaymentPlan.get(GetPaymentPlan.Input(1))).thenReturn(GetPaymentPlan.Output(plan))

        mvc.perform(get())

        verify(getPaymentPlan).get(GetPaymentPlan.Input(1))
    }

    @Test
    fun aCallerWhoIsNotAnOperatorCanReadItToo() {
        whenever(getPaymentPlan.get(GetPaymentPlan.Input(1))).thenReturn(GetPaymentPlan.Output(plan))

        assertThat(get().header("Requesting-User-Id", "7")).hasStatusOk().bodyJson().isStrictlyEqualTo(planJson)
    }

    @Test
    fun answersARetiredPlanAsRetired() {
        val retired = plan.copy(status = PlanStatus.RETIRED)
        whenever(getPaymentPlan.get(GetPaymentPlan.Input(1))).thenReturn(GetPaymentPlan.Output(retired))

        assertThat(get()).hasStatusOk().bodyJson().extractingPath("\$.status").isEqualTo("RETIRED")
    }

    @Test
    fun answers404WhenNoPlanHasThatId() {
        whenever(getPaymentPlan.get(GetPaymentPlan.Input(99))).doThrow(PaymentPlanNotFoundException(99))

        assertThat(get("/loan-app/v1/payment-plans/99")).hasStatus(404).bodyJson().isStrictlyEqualTo(
            """
            { "title": "Not Found", "status": 404, "detail": "We could not find that payment plan.", "code": "PLAN_NOT_FOUND" }
            """.trimIndent()
        )
    }

    @Test
    fun reportsAnIdThatIsNotANumberAsInvalidAndAsksNothing() {
        assertThat(get("/loan-app/v1/payment-plans/abc")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "planId", "code" to "NOT_A_NUMBER", "message" to "The plan must be a number."))
        )
        verifyNoInteractions(getPaymentPlan)
    }
}
