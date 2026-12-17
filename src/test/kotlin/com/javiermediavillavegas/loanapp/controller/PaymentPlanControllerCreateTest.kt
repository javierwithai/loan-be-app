package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.PaymentPlanAdapter
import com.javiermediavillavegas.loanapp.controller.validator.CreatePaymentPlanRequestValidator
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlan
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import com.javiermediavillavegas.loanapp.domain.model.PlanStatus
import com.javiermediavillavegas.loanapp.domain.services.inports.CreatePaymentPlan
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
 * Slice test (web layer only) of `POST /v1/payment-plans`, with the use case mocked: what the controller accepts, what
 * it passes to the domain and how it answers (the spec's "Creating" examples).
 */
@WebMvcTest(CreatePaymentPlanController::class)
@Import(CreatePaymentPlanRequestValidator::class, PaymentPlanAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class PaymentPlanControllerCreateTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var createPaymentPlan: CreatePaymentPlan

    private val createdAt = Instant.parse("2026-12-14T10:15:30Z")
    private val values = PaymentPlanValues("PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000)
    private val plan = PaymentPlan(1, "PAY_IN_4", "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000, PlanStatus.ACTIVE, createdAt)

    private val validBody = """
        { "code": "PAY_IN_4", "name": "Pay in 4", "installments": 4, "frequency": "BIWEEKLY",
          "aprBasisPoints": 0, "minAmount": 5000, "maxAmount": 100000 }
    """.trimIndent()

    private fun post(body: String? = validBody, userId: String? = "1") =
        mvc.post().uri("/loan-app/v1/payment-plans").contextPath("/loan-app").contentType(MediaType.APPLICATION_JSON).let { request ->
            val withBody = if (body != null) request.content(body) else request
            if (userId != null) withBody.header("Requesting-User-Id", userId) else withBody
        }

    private fun problemFieldErrors(vararg errors: String) =
        errors.joinToString(prefix = "[", postfix = "]")

    @Test
    fun createsThePlanAnswers201WithItsLocationAndTheDocumentedBody() {
        whenever(createPaymentPlan.create(CreatePaymentPlan.Input(1, values))).thenReturn(CreatePaymentPlan.Output(plan))

        val result = mvc.perform(post())

        assertThat(result).hasStatus(201)
        assertThat(result).headers().hasValue("Location", "/loan-app/v1/payment-plans/1")
        assertThat(result).bodyJson().isStrictlyEqualTo(
            """
            { "id": 1, "code": "PAY_IN_4", "name": "Pay in 4", "installments": 4, "frequency": "BIWEEKLY",
              "aprBasisPoints": 0, "minAmount": 5000, "maxAmount": 100000, "status": "ACTIVE",
              "createdAt": "2026-12-14T10:15:30Z" }
            """.trimIndent()
        )
    }

    @Test
    fun passesTheOperatorAndTheValuesOfTheRequestToTheUseCase() {
        whenever(createPaymentPlan.create(CreatePaymentPlan.Input(1, values))).thenReturn(CreatePaymentPlan.Output(plan))

        mvc.perform(post())

        verify(createPaymentPlan).create(CreatePaymentPlan.Input(1, values))
    }

    @Test
    fun answersTheViolationsTheDomainFoundWithoutChangingThem() {
        val violations = listOf(
            DomainViolation("code", ViolationRule.INVALID_FORMAT),
            DomainViolation("installments", ViolationRule.OUT_OF_RANGE, mapOf("min" to 1, "max" to 60)),
        )
        whenever(createPaymentPlan.create(CreatePaymentPlan.Input(1, values))).doThrow(ValidationFailedException(Subject.PAYMENT_PLAN, violations))

        assertThat(post()).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf("field" to "code", "code" to "INVALID_FORMAT", "message" to "The plan code must start with a capital letter and use only capital letters, digits and _."),
                mapOf("field" to "installments", "code" to "OUT_OF_RANGE", "params" to mapOf("min" to 1, "max" to 60), "message" to "The number of installments must be between 1 and 60."),
            )
        )
    }

    @Test
    fun answers403WhenTheDomainSaysTheCallerIsNotAnOperator() {
        whenever(createPaymentPlan.create(CreatePaymentPlan.Input(7, values))).doThrow(ForbiddenException())

        assertThat(post(userId = "7")).hasStatus(403).bodyJson().extractingPath("\$.code").isEqualTo("FORBIDDEN")
    }

    @Test
    fun answers409WhenTheCodeIsTaken() {
        whenever(createPaymentPlan.create(CreatePaymentPlan.Input(1, values)))
            .doThrow(PaymentPlanCodeAlreadyExistsException("PAY_IN_4"))

        assertThat(post()).hasStatus(409).bodyJson().extractingPath("\$.code").isEqualTo("PLAN_CODE_ALREADY_EXISTS")
    }

    // a request that cannot be read: the domain is never called

    @Test
    fun reportsEveryMissingFieldAtOnce() {
        assertThat(post(body = "{}")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                "code" to "plan code",
                "name" to "plan name",
                "installments" to "number of installments",
                "frequency" to "payment frequency",
                "aprBasisPoints" to "interest rate",
                "minAmount" to "minimum purchase",
                "maxAmount" to "maximum purchase",
            ).map { (field, label) ->
                mapOf("field" to field, "code" to "REQUIRED", "message" to "Enter the $label.")
            }
        )
        verifyNoInteractions(createPaymentPlan)
    }

    @Test
    fun reportsASingleMissingField() {
        val withoutInstallments = """
            { "code": "PAY_IN_4", "name": "Pay in 4", "frequency": "BIWEEKLY",
              "aprBasisPoints": 0, "minAmount": 5000, "maxAmount": 100000 }
        """.trimIndent()

        assertThat(post(body = withoutInstallments)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "installments", "code" to "REQUIRED", "message" to "Enter the number of installments."))
        )
        verifyNoInteractions(createPaymentPlan)
    }

    @Test
    fun aFieldThatIsExplicitlyNullIsMissingToo() {
        val nullName = validBody.replace("\"name\": \"Pay in 4\"", "\"name\": null")

        assertThat(post(body = nullName)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "name", "code" to "REQUIRED", "message" to "Enter the plan name."))
        )
    }

    @Test
    fun reportsAValueOfTheWrongTypeAsInvalid() {
        val body = validBody.replace("\"installments\": 4", "\"installments\": \"four\"")

        assertThat(post(body = body)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "installments", "code" to "INVALID", "message" to "Choose a valid number of installments."))
        )
        verifyNoInteractions(createPaymentPlan)
    }

    @Test
    fun reportsAnUnknownFrequencyAsInvalid() {
        val body = validBody.replace("BIWEEKLY", "WEEKLY")

        assertThat(post(body = body)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "frequency", "code" to "INVALID", "message" to "Choose a valid payment frequency."))
        )
    }

    @Test
    fun rejectsANumberWhereTheFrequencyShouldBeItsName() {
        val body = validBody.replace("\"BIWEEKLY\"", "1")

        assertThat(post(body = body)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "frequency", "code" to "INVALID", "message" to "Choose a valid payment frequency."))
        )
    }

    @Test
    fun reportsAMissingBody() {
        assertThat(post(body = null)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "<body>", "code" to "REQUIRED", "message" to "We could not read your request. Please try again."))
        )
    }

    @Test
    fun reportsAMissingOperatorHeader() {
        assertThat(post(userId = null)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "Requesting-User-Id", "code" to "REQUIRED", "message" to "We could not tell who you are. Please sign in again."))
        )
        verifyNoInteractions(createPaymentPlan)
    }

    @Test
    fun reportsAnOperatorHeaderThatIsNotANumber() {
        assertThat(post(userId = "abc")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "Requesting-User-Id", "code" to "NOT_A_NUMBER", "message" to "We could not tell who you are. Please sign in again."))
        )
        verifyNoInteractions(createPaymentPlan)
    }
}
