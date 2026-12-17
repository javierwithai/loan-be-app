package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.exception.DomainException
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.springframework.mock.web.MockHttpServletRequest

/** Unit test (no Spring) of the line [ApiExceptionHandler] writes for each refusal of the business. */
@Isolated
class RefusalLogTest {

    private val handler = ApiExceptionHandler()
    private val log = LogCapture(ApiExceptionHandler::class.java)
    private val request = MockHttpServletRequest("POST", "/loan-app/v1/payment-plans")
        .apply { addHeader("Requesting-User-Id", "7") }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    private fun lineFor(exception: DomainException): List<String> {
        handler.domainException(exception, request)
        return log.lines()
    }

    private fun refused(reason: String) = "WARN Refused POST /loan-app/v1/payment-plans: $reason, user 7"

    @Test
    fun saysThatTheUserIsNotAllowed() {
        assertThat(lineFor(ForbiddenException())).containsExactly(refused("FORBIDDEN"))
    }

    @Test
    fun saysWhichPlanWasNotFound() {
        assertThat(lineFor(PaymentPlanNotFoundException(99))).containsExactly(refused("PLAN_NOT_FOUND, plan 99"))
    }

    @Test
    fun saysWhichCodeIsTaken() {
        assertThat(lineFor(PaymentPlanCodeAlreadyExistsException("PAY_IN_4")))
            .containsExactly(refused("PLAN_CODE_ALREADY_EXISTS, code PAY_IN_4"))
    }

    @Test
    fun saysWhichPlanIsAlreadyRetired() {
        assertThat(lineFor(PaymentPlanAlreadyRetiredException(3)))
            .containsExactly(refused("PLAN_ALREADY_RETIRED, plan 3"))
    }

    @Test
    fun namesTheInvalidFieldsButNotWhatIsWrongWithTheirValues() {
        val exception = ValidationFailedException(
            Subject.PAYMENT_PLAN,
            listOf(
                DomainViolation("name", ViolationRule.BLANK),
                DomainViolation("installments", ViolationRule.OUT_OF_RANGE, mapOf("min" to 1, "max" to 60)),
            )
        )

        assertThat(lineFor(exception)).containsExactly(refused("VALIDATION_FAILED, fields name, installments"))
    }
}
