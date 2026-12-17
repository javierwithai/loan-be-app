package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.ProblemDetail
import org.springframework.mock.web.MockHttpServletRequest

/** Unit test of how the [ApiExceptionHandler] names the request key to the client: as the header it sent. */
class IdempotencyKeyFieldTest {

    private val handler = ApiExceptionHandler()
    private val request = MockHttpServletRequest("POST", "/loan-app/v1/merchants")

    @Test
    fun theProblemsOfTheKeyAndOfTheValuesAreToldTogether() {
        val exception = ValidationFailedException(
            Subject.MERCHANT,
            listOf(
                DomainViolation("idempotencyKey", ViolationRule.TOO_LONG, mapOf("max" to 64)),
                DomainViolation("name", ViolationRule.BLANK),
            ),
        )

        val problem: ProblemDetail = handler.domainException(exception, request)

        assertThat(problem.properties!!["errors"]).isEqualTo(
            listOf(
                FieldViolation(Subject.MERCHANT, "Idempotency-Key", FieldViolation.Code.TOO_LONG, mapOf("max" to 64)),
                FieldViolation(Subject.MERCHANT, "name", FieldViolation.Code.BLANK),
            ),
        )
    }
}
