package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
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
                  "detail": "Please correct 2 fields.",
                  "code": "VALIDATION_FAILED",
                  "errors": [
                    { "field": "installments", "code": "OUT_OF_RANGE", "params": { "min": 1, "max": 60 }, "message": "The number of installments must be between 1 and 60." },
                    { "field": "name", "code": "BLANK", "message": "Enter the plan name." }
                  ]
                }
                """.trimIndent()
            )
    }

    @Test
    fun aSingleInvalidValueSaysOneInvalidField() {
        assertThat(mvc.get().uri("/domain-errors/validation-single"))
            .hasStatus(400)
            .bodyJson().extractingPath("\$.detail").isEqualTo("Please correct 1 field.")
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
                  "detail": "You do not have permission to do this.",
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
                  "detail": "We could not find that payment plan.",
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
                  "detail": "There is already a plan with the code PAY_IN_4. Choose another code.",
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
                  "detail": "This plan is already retired.",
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
                Subject.PAYMENT_PLAN,
                listOf(
                    DomainViolation("installments", ViolationRule.OUT_OF_RANGE, mapOf("min" to 1, "max" to 60)),
                    DomainViolation("name", ViolationRule.BLANK),
                )
            )
        }

        @GetMapping("/validation-single")
        fun validationSingle() {
            throw ValidationFailedException(Subject.PAYMENT_PLAN, listOf(DomainViolation("name", ViolationRule.BLANK)))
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
