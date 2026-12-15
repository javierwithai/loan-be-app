package com.javiermediavillavegas.loanapp.controller

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.assertj.MockMvcTester
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * Slice test of how problems with the content of a request that Spring detects before our validators run are
 * answered (ARCHITECTURE.md, ERRORS): always 400 VALIDATION_FAILED, like our validators' errors. A test-only
 * controller declares typed parameters and a typed body, the way real controllers do.
 */
@WebMvcTest(controllers = [RequestContentErrorsTest.TypedController::class])
@Import(RequestContentErrorsTest.TypedController::class)
class RequestContentErrorsTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @Test
    fun missingHeaderIsRequired() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks?page=1"))
            .hasStatus(400)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "Please correct 1 field.",
                  "code": "VALIDATION_FAILED",
                  "errors": [
                    { "field": "Requesting-User-Id", "code": "REQUIRED", "message": "We could not tell who you are. Please sign in again." }
                  ]
                }
                """.trimIndent()
            )
    }

    @Test
    fun headerOfTheWrongTypeIsInvalid() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks?page=1").header("Requesting-User-Id", "abc"))
            .hasStatus(400)
            .bodyJson().extractingPath("\$.errors").isEqualTo(
                listOf(mapOf("field" to "Requesting-User-Id", "code" to "NOT_A_NUMBER", "message" to "We could not tell who you are. Please sign in again."))
            )
    }

    @Test
    fun pathVariableOfTheWrongTypeIsInvalid() {
        assertThat(mvc.get().uri("/request-errors/users/abc/tasks?page=1").header("Requesting-User-Id", "7"))
            .hasStatus(400)
            .bodyJson().extractingPath("\$.errors").isEqualTo(
                listOf(mapOf("field" to "userId", "code" to "NOT_A_NUMBER", "message" to "The userId must be a number."))
            )
    }

    @Test
    fun missingQueryParameterIsRequired() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks").header("Requesting-User-Id", "7"))
            .hasStatus(400)
            .bodyJson().extractingPath("\$.errors").isEqualTo(
                listOf(mapOf("field" to "page", "code" to "REQUIRED", "message" to "Enter the page."))
            )
    }

    @Test
    fun queryParameterOfTheWrongTypeIsInvalid() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks?page=first").header("Requesting-User-Id", "7"))
            .hasStatus(400)
            .bodyJson().extractingPath("\$.errors").isEqualTo(
                listOf(mapOf("field" to "page", "code" to "NOT_A_NUMBER", "message" to "The page must be a number."))
            )
    }

    @Test
    fun jsonFieldOfTheWrongTypeIsInvalid() {
        assertThat(
            mvc.post().uri("/request-errors/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    { "title": "groceries", "count": "many", "lines": [] }
                    """.trimIndent()
                )
        )
            .hasStatus(400)
            .bodyJson().extractingPath("\$.errors").isEqualTo(
                listOf(mapOf("field" to "count", "code" to "INVALID", "message" to "Choose a valid count."))
            )
    }

    @Test
    fun nestedJsonFieldOfTheWrongTypeIsReportedWithItsPath() {
        assertThat(
            mvc.post().uri("/request-errors/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    { "title": "groceries", "count": 1, "lines": [ { "quantity": "two" } ] }
                    """.trimIndent()
                )
        )
            .hasStatus(400)
            .bodyJson().extractingPath("\$.errors").isEqualTo(
                listOf(
                    mapOf("field" to "lines[0].quantity", "code" to "INVALID", "message" to "Choose a valid lines[0].quantity.")
                )
            )
    }

    @Test
    fun jsonOfTheWrongShapeIsInvalid() {
        assertThat(
            mvc.post().uri("/request-errors/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[ 1, 2 ]")
        )
            .hasStatus(400)
            .bodyJson().extractingPath("\$.errors").isEqualTo(
                listOf(mapOf("field" to "<body>", "code" to "INVALID", "message" to "We could not read your request. Please try again."))
            )
    }

    @Test
    fun missingBodyIsRequired() {
        assertThat(mvc.post().uri("/request-errors/orders").contentType(MediaType.APPLICATION_JSON))
            .hasStatus(400)
            .bodyJson().extractingPath("\$.errors").isEqualTo(
                listOf(mapOf("field" to "<body>", "code" to "REQUIRED", "message" to "We could not read your request. Please try again."))
            )
    }

    @Test
    fun validRequestIsNotRejected() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks?page=1").header("Requesting-User-Id", "7"))
            .hasStatusOk()
    }

    /** Test-only endpoints with typed parameters and body. Nested in the test, so no other context picks it up. */
    @RestController
    @RequestMapping("/request-errors")
    class TypedController {

        @GetMapping("/users/{userId}/tasks")
        fun tasks(
            @RequestHeader("Requesting-User-Id") requestingUserId: Long,
            @PathVariable userId: Long,
            @RequestParam page: Int,
        ) {
            // Empty on purpose: only Spring's binding of the header, path variable and parameter is under test.
        }

        @PostMapping("/orders")
        fun orders(@RequestBody order: Order) {
            // Empty on purpose: only Spring's binding of the JSON body is under test.
        }

        data class Order(val title: String, val count: Int, val lines: List<Line>)

        data class Line(val quantity: Int)
    }
}
