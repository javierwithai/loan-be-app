package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.MerchantAdapter
import com.javiermediavillavegas.loanapp.controller.validator.RegisterMerchantRequestValidator
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterMerchant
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

/** Slice test (web layer only) of `POST /v1/merchants`, with the use case mocked. */
@WebMvcTest(RegisterMerchantController::class)
@Import(RegisterMerchantRequestValidator::class, MerchantAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class RegisterMerchantControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var registerMerchant: RegisterMerchant

    private val values = MerchantValues("Book Store")
    private val input = RegisterMerchant.Input(1, values, "order-1")
    private val bookStore = Merchant(5, "Book Store", Instant.parse("2026-12-17T10:15:30Z"))

    private fun post(body: String? = """{ "name": "Book Store" }""", userId: String? = "1", key: String? = "order-1") =
        mvc.post().uri("/loan-app/v1/merchants").contextPath("/loan-app").contentType(MediaType.APPLICATION_JSON)
            .let { request -> if (body != null) request.content(body) else request }
            .let { request -> if (userId != null) request.header("Requesting-User-Id", userId) else request }
            .let { request -> if (key != null) request.header("Idempotency-Key", key) else request }

    @Test
    fun registersTheMerchantForTheOperatorAndAnswers201WithItsLocationAndTheDocumentedBody() {
        whenever(registerMerchant.register(input)).thenReturn(RegisterMerchant.Output(bookStore))

        val result = mvc.perform(post())

        assertThat(result).hasStatus(201)
        assertThat(result).headers().hasValue("Location", "/loan-app/v1/merchants/5")
        assertThat(result).bodyJson().isStrictlyEqualTo(
            """
            { "id": 5, "name": "Book Store", "createdAt": "2026-12-17T10:15:30Z" }
            """.trimIndent()
        )
        verify(registerMerchant).register(input)
    }

    @Test
    fun reportsAMissingName() {
        assertThat(post("{}")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
            mapOf("field" to "name", "code" to "REQUIRED", "message" to "Enter a name."),
            )
        )
        verifyNoInteractions(registerMerchant)
    }

    @Test
    fun reportsAMissingBody() {
        assertThat(post(body = null)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
            mapOf("field" to "<body>", "code" to "REQUIRED", "message" to "We could not read your request. Please try again."),
            )
        )
        verifyNoInteractions(registerMerchant)
    }

    @Test
    fun reportsAMissingUserHeader() {
        assertThat(post(userId = null)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
            mapOf("field" to "Requesting-User-Id", "code" to "REQUIRED", "message" to "We could not tell who you are. Please sign in again."),
            )
        )
        verifyNoInteractions(registerMerchant)
    }

    @Test
    fun reportsAUserHeaderThatIsNotANumber() {
        assertThat(post(userId = "abc")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
            mapOf("field" to "Requesting-User-Id", "code" to "NOT_A_NUMBER", "message" to "We could not tell who you are. Please sign in again."),
            )
        )
        verifyNoInteractions(registerMerchant)
    }

    @Test
    fun answers403WhenTheRequestingUserIsNotAnOperator() {
        whenever(registerMerchant.register(RegisterMerchant.Input(20, values, "order-1"))).doThrow(ForbiddenException())

        assertThat(post(userId = "20")).hasStatus(403).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson()
            .isStrictlyEqualTo(
                """
                { "title": "Forbidden", "status": 403, "detail": "You do not have permission to do this.",
                  "code": "FORBIDDEN" }
                """.trimIndent()
            )
    }

    @Test
    fun answersTheViolationsTheDomainFoundInTheWordsOfAMerchant() {
        val violations = listOf(DomainViolation("name", ViolationRule.BLANK))
        whenever(registerMerchant.register(input)).doThrow(ValidationFailedException(Subject.MERCHANT, violations))

        assertThat(post()).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "name", "code" to "BLANK", "message" to "Enter a name."))
        )
    }

    @Test
    fun reportsAMissingKey() {
        assertThat(post(key = null)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "Idempotency-Key", "code" to "REQUIRED", "message" to "Send a request key."))
        )
        verifyNoInteractions(registerMerchant)
    }

    @Test
    fun answersAKeyThatIsTooLongNamedAsTheHeaderTheCallerSent() {
        val violations = listOf(DomainViolation("idempotencyKey", ViolationRule.TOO_LONG, mapOf("max" to 64)))
        whenever(registerMerchant.register(input)).doThrow(ValidationFailedException(Subject.MERCHANT, violations))

        assertThat(post()).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf(
                    "field" to "Idempotency-Key",
                    "code" to "TOO_LONG",
                    "params" to mapOf("max" to 64),
                    "message" to "The request key can have at most 64 characters.",
                )
            )
        )
    }

    @Test
    fun answers409WhenTheOperationWasAlreadyPerformed() {
        whenever(registerMerchant.register(input)).doThrow(OperationAlreadyPerformedException())

        assertThat(post()).hasStatus(409).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson()
            .isStrictlyEqualTo(
                """
                { "title": "Conflict", "status": 409, "detail": "The operation has already been performed.",
                  "code": "OPERATION_ALREADY_PERFORMED" }
                """.trimIndent()
            )
    }
}
