package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.domain.exception.LoanNotFoundException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.assertj.MockMvcTester
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Slice test (web layer only, no database) of how the [ApiExceptionHandler] answers the exceptions of a loan
 * (ARCHITECTURE.md, ERRORS). A test-only controller throws each one; the real handler turns it into the response.
 */
@WebMvcTest(controllers = [LoanExceptionsHandlerTest.ThrowingController::class])
@Import(LoanExceptionsHandlerTest.ThrowingController::class)
class LoanExceptionsHandlerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @Test
    fun aLoanThatDoesNotExistIsNotFound() {
        assertThat(mvc.get().uri("/loan-errors/not-found"))
            .hasStatus(404)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Not Found",
                  "status": 404,
                  "detail": "We could not find that loan.",
                  "code": "LOAN_NOT_FOUND"
                }
                """.trimIndent()
            )
    }

    /** Test-only endpoint that throws the exception of a loan. Nested in the test, so no other context picks it up. */
    @RestController
    @RequestMapping("/loan-errors")
    class ThrowingController {

        @GetMapping("/not-found")
        fun notFound() {
            throw LoanNotFoundException(99)
        }
    }
}
