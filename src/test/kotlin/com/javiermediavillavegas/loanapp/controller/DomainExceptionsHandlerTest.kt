package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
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
 * Slice test (web layer only, no database) of how the [ApiExceptionHandler] answers the exceptions of the domain
 * (ARCHITECTURE.md, ERRORS). A test-only controller throws each one; the real handler turns it into the response.
 */
@WebMvcTest(controllers = [DomainExceptionsHandlerTest.ThrowingController::class])
@Import(DomainExceptionsHandlerTest.ThrowingController::class)
class DomainExceptionsHandlerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @Test
    fun invalidValuesAreAValidationFailureThatListsEveryViolation() {
        assertThat(mvc.get().uri("/domain-errors/validation"))
            .hasStatus(400)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "The request has 2 invalid fields.",
                  "code": "VALIDATION_FAILED",
                  "errors": [
                    { "field": "installments", "code": "INVALID", "message": "Must be between 1 and 60." },
                    { "field": "name", "code": "INVALID", "message": "Must not be blank." }
                  ]
                }
                """.trimIndent()
            )
    }

    @Test
    fun aSingleInvalidValueSaysOneInvalidField() {
        assertThat(mvc.get().uri("/domain-errors/validation-single"))
            .hasStatus(400)
            .bodyJson().extractingPath("\$.detail").isEqualTo("The request has 1 invalid field.")
    }

    @Test
    fun aCallerThatIsNotAllowedGetsForbidden() {
        assertThat(mvc.get().uri("/domain-errors/forbidden"))
            .hasStatus(403)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Forbidden",
                  "status": 403,
                  "detail": "The requesting user is not allowed to perform this operation.",
                  "code": "FORBIDDEN"
                }
                """.trimIndent()
            )
    }

    @Test
    fun aPlanThatDoesNotExistIsNotFound() {
        assertThat(mvc.get().uri("/domain-errors/not-found"))
            .hasStatus(404)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Not Found",
                  "status": 404,
                  "detail": "Payment plan 99 does not exist.",
                  "code": "PLAN_NOT_FOUND"
                }
                """.trimIndent()
            )
    }

    @Test
    fun aCodeThatIsTakenIsAConflict() {
        assertThat(mvc.get().uri("/domain-errors/code-taken"))
            .hasStatus(409)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Conflict",
                  "status": 409,
                  "detail": "A payment plan with code PAY_IN_4 already exists.",
                  "code": "PLAN_CODE_ALREADY_EXISTS"
                }
                """.trimIndent()
            )
    }

    @Test
    fun aPlanThatIsAlreadyRetiredIsAConflict() {
        assertThat(mvc.get().uri("/domain-errors/already-retired"))
            .hasStatus(409)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().isStrictlyEqualTo(
                """
                {
                  "title": "Conflict",
                  "status": 409,
                  "detail": "Payment plan 1 is already retired.",
                  "code": "PLAN_ALREADY_RETIRED"
                }
                """.trimIndent()
            )
    }

    /** Test-only endpoints that throw the exceptions of the domain. Nested in the test, so no other context picks it up. */
    @RestController
    @RequestMapping("/domain-errors")
    class ThrowingController {

        @GetMapping("/validation")
        fun validation() {
            throw ValidationFailedException(
                listOf(
                    DomainViolation("installments", "Must be between 1 and 60."),
                    DomainViolation("name", "Must not be blank."),
                )
            )
        }

        @GetMapping("/validation-single")
        fun validationSingle() {
            throw ValidationFailedException(listOf(DomainViolation("name", "Must not be blank.")))
        }

        @GetMapping("/forbidden")
        fun forbidden() {
            throw ForbiddenException()
        }

        @GetMapping("/not-found")
        fun notFound() {
            throw PaymentPlanNotFoundException(99)
        }

        @GetMapping("/code-taken")
        fun codeTaken() {
            throw PaymentPlanCodeAlreadyExistsException("PAY_IN_4")
        }

        @GetMapping("/already-retired")
        fun alreadyRetired() {
            throw PaymentPlanAlreadyRetiredException(1)
        }
    }
}
