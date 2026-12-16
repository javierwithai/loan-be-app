package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation
import com.javiermediavillavegas.loanapp.controller.validator.ValidationException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.context.request.ServletWebRequest

/**
 * Unit test (no Spring) of the lines [ApiExceptionHandler] writes for a request it cannot read (a warning) and for an
 * unexpected failure (an error).
 */
@Isolated
class UnreadableAndFailedRequestLogTest {

    private val handler = ApiExceptionHandler()
    private val log = LogCapture(ApiExceptionHandler::class.java)
    private val request = MockHttpServletRequest("POST", "/loan-app/v1/payment-plans")
        .apply { addHeader("Requesting-User-Id", "7") }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    @Test
    fun warnsWithTheFieldsOurValidatorsRefused() {
        val exception = ValidationException(
            listOf(
                FieldViolation(Subject.PAYMENT_PLAN, "code", FieldViolation.Code.REQUIRED),
                FieldViolation(Subject.PAYMENT_PLAN, "name", FieldViolation.Code.REQUIRED),
            )
        )

        handler.validationFailed(exception, request)

        assertThat(log.lines()).containsExactly(
            "WARN Refused POST /loan-app/v1/payment-plans: VALIDATION_FAILED, fields code, name, user 7"
        )
    }

    @Test
    fun warnsWithTheFieldSpringCouldNotRead() {
        handler.handleMissingServletRequestParameter(
            MissingServletRequestParameterException("page", "int"),
            HttpHeaders(), HttpStatus.BAD_REQUEST, ServletWebRequest(request, MockHttpServletResponse()),
        )

        assertThat(log.lines()).containsExactly(
            "WARN Refused POST /loan-app/v1/payment-plans: VALIDATION_FAILED, fields page, user 7"
        )
    }

    @Test
    fun writesAnErrorWithWhatWasAskedWhenSomethingFails() {
        handler.unexpected(IllegalStateException("boom"), request)

        assertThat(log.lines()).containsExactly("ERROR Failed POST /loan-app/v1/payment-plans, user 7")
    }
}
