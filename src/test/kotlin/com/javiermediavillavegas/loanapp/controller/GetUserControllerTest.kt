package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.UserAdapter
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.inports.GetUser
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

/** Slice test (web layer only) of `GET /v1/users/{userId}`, with the use case mocked. */
@WebMvcTest(GetUserController::class)
@Import(UserAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class GetUserControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var getUser: GetUser

    private val ana = User(20, "Ana", "García", 30, "ana@example.com", 150_000, Instant.parse("2026-12-17T10:15:30Z"))

    private fun get(uri: String, userId: String?) =
        mvc.get().uri(uri).contextPath("/loan-app").let { request ->
            if (userId != null) request.header("Requesting-User-Id", userId) else request
        }

    @Test
    fun answersTheUserToThemselves() {
        whenever(getUser.get(GetUser.Input(20, 20))).thenReturn(GetUser.Output(ana))

        val result = mvc.perform(get("/loan-app/v1/users/20", "20"))

        assertThat(result).hasStatus(200)
        assertThat(result).bodyJson().isStrictlyEqualTo(
            """
            { "id": 20, "firstName": "Ana", "lastName": "García", "age": 30, "email": "ana@example.com",
              "creditLimit": 150000, "createdAt": "2026-12-17T10:15:30Z" }
            """.trimIndent()
        )
        verify(getUser).get(GetUser.Input(20, 20))
    }

    @Test
    fun answers403WhenTheRequestingUserIsAnotherOne() {
        whenever(getUser.get(GetUser.Input(30, 20))).doThrow(ForbiddenException())

        assertThat(get("/loan-app/v1/users/20", "30")).hasStatus(403).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson()
            .isStrictlyEqualTo(
                """
                { "title": "Forbidden", "status": 403, "detail": "You do not have permission to do this.", "code": "FORBIDDEN" }
                """.trimIndent()
            )
    }

    @Test
    fun answers404WhenTheUserIsNotRegistered() {
        whenever(getUser.get(GetUser.Input(40, 40))).doThrow(UserNotFoundException(40))

        assertThat(get("/loan-app/v1/users/40", "40")).hasStatus(404).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson()
            .isStrictlyEqualTo(
                """
                { "title": "Not Found", "status": 404, "detail": "We could not find that user.", "code": "USER_NOT_FOUND" }
                """.trimIndent()
            )
    }

    @Test
    fun reportsAMissingUserHeaderAndAsksNothing() {
        assertThat(get("/loan-app/v1/users/20", null)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "Requesting-User-Id", "code" to "REQUIRED", "message" to "We could not tell who you are. Please sign in again."))
        )
        verifyNoInteractions(getUser)
    }

    @Test
    fun reportsAUserHeaderThatIsNotANumberAndAsksNothing() {
        assertThat(get("/loan-app/v1/users/20", "abc")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "Requesting-User-Id", "code" to "NOT_A_NUMBER", "message" to "We could not tell who you are. Please sign in again."))
        )
        verifyNoInteractions(getUser)
    }

    @Test
    fun reportsAnIdThatIsNotANumberAndAsksNothing() {
        assertThat(get("/loan-app/v1/users/abc", "20")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "userId", "code" to "NOT_A_NUMBER", "message" to "The user must be a number."))
        )
        verifyNoInteractions(getUser)
    }
}
