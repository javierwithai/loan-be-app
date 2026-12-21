package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.UserAdapter
import com.javiermediavillavegas.loanapp.controller.validator.RegisterUserRequestValidator
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.EmailAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.UserAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.model.UserValues
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterUser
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

/** Slice test (web layer only) of `POST /v1/users`, with the use case mocked. */
@WebMvcTest(RegisterUserController::class)
@Import(RegisterUserRequestValidator::class, UserAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class RegisterUserControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var registerUser: RegisterUser

    private val values = UserValues("Ana", "García", 30, "ana@example.com")
    private val input = RegisterUser.Input(20, values)
    private val ana = User(20, "Ana", "García", 30, "ana@example.com", 150_000, Instant.parse("2026-12-17T10:15:30Z"))

    private val validBody =
        """{ "id": 20, "firstName": "Ana", "lastName": "García", "age": 30, "email": "ana@example.com" }"""

    private fun post(body: String? = validBody) =
        mvc.post().uri("/loan-app/v1/users").contextPath("/loan-app").contentType(MediaType.APPLICATION_JSON)
            .let { request -> if (body != null) request.content(body) else request }

    @Test
    fun registersTheUserAndAnswers201WithItsLocationAndTheDocumentedBody() {
        whenever(registerUser.register(input)).thenReturn(RegisterUser.Output(ana))

        val result = mvc.perform(post())

        assertThat(result).hasStatus(201)
        assertThat(result).headers().hasValue("Location", "/loan-app/v1/users/20")
        assertThat(result).bodyJson().isStrictlyEqualTo(
            """
            { "id": 20, "firstName": "Ana", "lastName": "García", "age": 30, "email": "ana@example.com",
              "creditLimit": 150000, "createdAt": "2026-12-17T10:15:30Z" }
            """.trimIndent()
        )
        verify(registerUser).register(input)
    }

    @Test
    fun registersAUserWithoutAnIdAndAnswersWithTheIdThatWasAssigned() {
        val withoutId = RegisterUser.Input(null, values)
        whenever(registerUser.register(withoutId)).thenReturn(RegisterUser.Output(ana.copy(id = 501)))

        val result = mvc.perform(post(validBody.replace("\"id\": 20, ", "")))

        assertThat(result).hasStatus(201)
        assertThat(result).headers().hasValue("Location", "/loan-app/v1/users/501")
        assertThat(result).bodyJson().extractingPath("\$.id").isEqualTo(501)
        verify(registerUser).register(withoutId)
    }

    @Test
    fun registersAUserWhoseIdIsNull() {
        val withoutId = RegisterUser.Input(null, values)
        whenever(registerUser.register(withoutId)).thenReturn(RegisterUser.Output(ana.copy(id = 502)))

        assertThat(post(validBody.replace("\"id\": 20", "\"id\": null"))).hasStatus(201)

        verify(registerUser).register(withoutId)
    }

    @Test
    fun reportsEveryMissingFieldAtOnce() {
        assertThat(post("{}")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf("field" to "firstName", "code" to "REQUIRED", "message" to "Enter a name."),
                mapOf("field" to "lastName", "code" to "REQUIRED", "message" to "Enter a last name."),
                mapOf("field" to "age", "code" to "REQUIRED", "message" to "Enter your age."),
                mapOf("field" to "email", "code" to "REQUIRED", "message" to "Enter an email address."),
            )
        )
        verifyNoInteractions(registerUser)
    }

    @Test
    fun reportsAMissingBody() {
        assertThat(post(null)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf("field" to "<body>", "code" to "REQUIRED", "message" to "We could not read your request. Please try again."),
            )
        )
        verifyNoInteractions(registerUser)
    }

    @Test
    fun refusesAnAgeWithDecimals() {
        assertThat(post(validBody.replace("\"age\": 30", "\"age\": 18.5"))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf("field" to "age", "code" to "INVALID", "message" to "The age must be a whole number."),
            )
        )
        verifyNoInteractions(registerUser)
    }

    @Test
    fun refusesAnAgeThatIsNotANumber() {
        assertThat(post(validBody.replace("\"age\": 30", "\"age\": \"thirty\""))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf("field" to "age", "code" to "INVALID", "message" to "The age must be a whole number."),
            )
        )
        verifyNoInteractions(registerUser)
    }

    @Test
    fun refusesAnIdThatIsNotANumber() {
        assertThat(post(validBody.replace("\"id\": 20", "\"id\": \"abc\""))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf("field" to "id", "code" to "INVALID", "message" to "We could not tell who you are. Please sign in again."),
            )
        )
        verifyNoInteractions(registerUser)
    }

    @Test
    fun acceptsAWholeAgeWrittenWithADecimalPoint() {
        val expected = RegisterUser.Input(20, values.copy(age = 30))
        whenever(registerUser.register(expected)).thenReturn(RegisterUser.Output(ana))

        assertThat(post(validBody.replace("\"age\": 30", "\"age\": 30.0"))).hasStatus(201)

        verify(registerUser).register(expected)
    }

    @Test
    fun leavesAnEnormousAgeForTheDomainToRefuse() {
        val expected = RegisterUser.Input(20, values.copy(age = Int.MAX_VALUE))
        whenever(registerUser.register(expected)).thenReturn(RegisterUser.Output(ana))

        assertThat(post(validBody.replace("\"age\": 30", "\"age\": 100000000000000000000"))).hasStatus(201)

        verify(registerUser).register(expected)
    }

    @Test
    fun leavesAHugeNegativeAgeForTheDomainToRefuse() {
        val expected = RegisterUser.Input(20, values.copy(age = Int.MIN_VALUE))
        whenever(registerUser.register(expected)).thenReturn(RegisterUser.Output(ana))

        assertThat(post(validBody.replace("\"age\": 30", "\"age\": -100000000000000000000"))).hasStatus(201)

        verify(registerUser).register(expected)
    }

    @Test
    fun answersTheViolationsTheDomainFoundInTheWordsOfAUser() {
        val violations = listOf(DomainViolation("age", ViolationRule.AT_LEAST, mapOf("min" to 18)))
        whenever(registerUser.register(input)).doThrow(ValidationFailedException(Subject.USER, violations))

        assertThat(post()).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf(
                    "field" to "age",
                    "code" to "AT_LEAST",
                    "params" to mapOf("min" to 18),
                    "message" to "You must be at least 18 years old.",
                ),
            )
        )
    }

    @Test
    fun aUserAlreadyRegisteredIsAConflict() {
        whenever(registerUser.register(input)).doThrow(UserAlreadyRegisteredException(20))

        assertThat(post()).hasStatus(409).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson().isStrictlyEqualTo(
            """
            { "title": "Conflict", "status": 409, "detail": "You are already registered.", "code": "USER_ALREADY_REGISTERED" }
            """.trimIndent()
        )
    }

    @Test
    fun aTakenEmailIsAConflict() {
        whenever(registerUser.register(input)).doThrow(EmailAlreadyRegisteredException())

        assertThat(post()).hasStatus(409).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson().isStrictlyEqualTo(
            """
            { "title": "Conflict", "status": 409, "detail": "That email address is already registered.", "code": "EMAIL_ALREADY_REGISTERED" }
            """.trimIndent()
        )
    }
}
