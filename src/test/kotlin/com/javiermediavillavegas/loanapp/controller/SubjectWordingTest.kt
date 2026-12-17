package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import java.beans.PropertyChangeEvent
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.TypeMismatchException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.web.context.request.ServletWebRequest

/** Unit test of how the subject of a problem chooses its words. */
class SubjectWordingTest {

    private val handler = ApiExceptionHandler()

    @Test
    fun onlyThePlanCodeHasTheSentenceThatSaysHowToWriteIt() {
        val violation = FieldViolation(Subject.QUOTE, "code", FieldViolation.Code.INVALID_FORMAT)

        assertThat(violation.message).isEqualTo("The code has an invalid format.")
    }

    @Test
    fun anErrorSpringFindsInAQuoteIsAboutTheQuote() {
        val request = MockHttpServletRequest("GET", "/loan-app/v1/quotes").apply { contextPath = "/loan-app" }
        val mismatch = TypeMismatchException(PropertyChangeEvent(Any(), "amount", null, "abc"), Long::class.javaObjectType)

        val response = handler.handleTypeMismatch(
            mismatch, HttpHeaders(), HttpStatus.BAD_REQUEST, ServletWebRequest(request),
        )

        val problem = response!!.body as ProblemDetail
        assertThat(problem.properties!!["errors"]).isEqualTo(
            listOf(FieldViolation(Subject.QUOTE, "amount", FieldViolation.Code.NOT_A_NUMBER)),
        )
    }
}
