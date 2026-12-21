package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.UserAdapter
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.inports.ListUsers
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.assertj.MockMvcTester

/** Slice test (web layer only) of `GET /v1/users`, with the use case mocked. */
@WebMvcTest(ListUsersController::class)
@Import(UserAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class ListUsersControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var listUsers: ListUsers

    private val ana = User(20, "Ana", "García", 30, "ana@example.com", 150_000, Instant.parse("2026-12-16T10:15:30Z"))
    private val luis = User(30, "Luis", "Pérez", 18, "luis@example.com", 150_000, Instant.parse("2026-12-18T10:15:30Z"))

    private fun get(userId: String?) =
        mvc.get().uri("/loan-app/v1/users").contextPath("/loan-app")
            .let { request -> if (userId != null) request.header("Requesting-User-Id", userId) else request }

    @Test
    fun listsTheUsersInTheOrderTheUseCaseGivesThemWithTheDocumentedBody() {
        whenever(listUsers.list(ListUsers.Input(1))).thenReturn(ListUsers.Output(listOf(luis, ana)))

        val result = mvc.perform(get(userId = "1"))

        assertThat(result).hasStatus(200).hasContentType(MediaType.APPLICATION_JSON)
        assertThat(result).bodyJson().extractingPath("\$[*].id").isEqualTo(listOf(30, 20))
        assertThat(result).bodyJson().extractingPath("\$[0]").isEqualTo(
            mapOf(
                "id" to 30, "firstName" to "Luis", "lastName" to "Pérez", "age" to 18,
                "email" to "luis@example.com", "creditLimit" to 150000, "createdAt" to "2026-12-18T10:15:30Z",
            ),
        )
    }

    @Test
    fun answersAnEmptyListWhenNobodyIsRegistered() {
        whenever(listUsers.list(ListUsers.Input(1))).thenReturn(ListUsers.Output(emptyList()))

        assertThat(mvc.perform(get(userId = "1"))).hasStatus(200).bodyJson().isStrictlyEqualTo("[]")
    }

    @Test
    fun refusesAUserWhoIsNotAnOperator() {
        whenever(listUsers.list(ListUsers.Input(20))).doThrow(ForbiddenException())

        assertThat(mvc.perform(get(userId = "20"))).hasStatus(403).hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                { "title": "Forbidden", "status": 403, "detail": "You do not have permission to do this.",
                  "code": "FORBIDDEN" }
                """.trimIndent(),
            )
    }

    @Test
    fun reportsAMissingUserHeader() {
        assertThat(mvc.perform(get(userId = null))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf(
                    "field" to "Requesting-User-Id",
                    "code" to "REQUIRED",
                    "message" to "We could not tell who you are. Please sign in again.",
                ),
            ),
        )
        verifyNoInteractions(listUsers)
    }

    @Test
    fun reportsAUserHeaderThatIsNotANumber() {
        assertThat(mvc.perform(get(userId = "abc"))).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(
                mapOf(
                    "field" to "Requesting-User-Id",
                    "code" to "NOT_A_NUMBER",
                    "message" to "We could not tell who you are. Please sign in again.",
                ),
            ),
        )
        verifyNoInteractions(listUsers)
    }
}
