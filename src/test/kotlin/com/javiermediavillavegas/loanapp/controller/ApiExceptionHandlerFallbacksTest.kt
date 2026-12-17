package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import java.beans.PropertyChangeEvent
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test
import org.springframework.beans.TypeMismatchException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.mock.http.MockHttpInputMessage
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.web.bind.ServletRequestBindingException
import org.springframework.web.context.request.ServletWebRequest
import tools.jackson.core.JacksonException
import tools.jackson.databind.json.JsonMapper

/**
 * Unit test (no Spring) of the paths of [ApiExceptionHandler] that requests in the slice tests do not reach: request
 * errors handed back to Spring (which keep no "code"), unusual causes of an unreadable body, the messages for
 * non-numeric types, and the request id in the 500 body. The handler is called directly with each exception.
 */
class ApiExceptionHandlerFallbacksTest {

    private val handler = ApiExceptionHandler()
    private val request = MockHttpServletRequest()
    private val webRequest = ServletWebRequest(request, MockHttpServletResponse())

    @Test
    fun handsOtherBindingErrorsBackToSpringWithoutCode() {
        val response = handler.handleServletRequestBindingException(
            ServletRequestBindingException("Missing cookie 'session'"),
            HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest,
        )

        assertThat(problem(response).status).isEqualTo(400)
        assertThat(problem(response).properties).isNull()
    }

    @Test
    fun handsTypeErrorsWithoutANameBackToSpringWithoutCode() {
        val response = handler.handleTypeMismatch(
            TypeMismatchException("abc", Long::class.javaObjectType), HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest,
        )

        assertThat(problem(response).status).isEqualTo(400)
        assertThat(problem(response).properties).isNull()
    }

    @Test
    fun reportsANamedTypeErrorOnANumberAsMustBeANumber() {
        val response = handler.handleTypeMismatch(
            typeMismatch("page", Int::class.javaObjectType), HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest,
        )

        assertThat(errors(response)).containsExactly(
            FieldViolation(Subject.REQUEST, "page", FieldViolation.Code.NOT_A_NUMBER)
        )
    }

    @Test
    fun reportsATypeErrorOnANonNumberAsAnInvalidValue() {
        val response = handler.handleTypeMismatch(
            typeMismatch("from", LocalDate::class.java), HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest,
        )

        assertThat(errors(response)).containsExactly(
            FieldViolation(Subject.REQUEST, "from", FieldViolation.Code.INVALID)
        )
    }

    @Test
    fun reportsATypeErrorWithoutTargetTypeAsAnInvalidValue() {
        val response = handler.handleTypeMismatch(
            typeMismatchWithoutTargetType("from"), HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest,
        )

        assertThat(errors(response)).containsExactly(
            FieldViolation(Subject.REQUEST, "from", FieldViolation.Code.INVALID)
        )
    }

    @Test
    fun reportsAnUnreadableBodyWithANonJacksonCauseAsMalformed() {
        val unreadable = HttpMessageNotReadableException(
            "Could not read body", IllegalStateException("broken stream"), emptyBody(),
        )

        val response = handler.handleHttpMessageNotReadable(unreadable, HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest)

        assertThat(errors(response)).containsExactly(
            FieldViolation(Subject.REQUEST, "<body>", FieldViolation.Code.MALFORMED)
        )
    }

    @Test
    fun findsTheJacksonCauseDeeperInTheCauseChain() {
        val wrongType = catchThrowableOfType(JacksonException::class.java) {
            JsonMapper.builder().build().readValue("{ \"count\": \"many\" }", Counter::class.java)
        }
        val unreadable = HttpMessageNotReadableException(
            "Could not read body", IllegalStateException("wrapped", wrongType), emptyBody(),
        )

        val response = handler.handleHttpMessageNotReadable(unreadable, HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest)

        assertThat(errors(response)).containsExactly(
            FieldViolation(Subject.REQUEST, "count", FieldViolation.Code.INVALID)
        )
    }

    @Test
    fun includesTheRequestIdInTheUnexpectedErrorBody() {
        request.setAttribute(RequestIdFilter.ATTRIBUTE, "123e4567-e89b-12d3-a456-426614174000")

        val problem = handler.unexpected(IllegalStateException("Failing on purpose"), request)

        assertThat(problem.properties)
            .containsEntry("code", "INTERNAL_ERROR")
            .containsEntry("requestId", "123e4567-e89b-12d3-a456-426614174000")
    }

    private fun typeMismatch(name: String, requiredType: Class<*>) =
        TypeMismatchException(PropertyChangeEvent(Any(), name, null, "abc"), requiredType)

    // Kotlin sees the target type of that constructor as never null (and would pick another constructor, one without
    // the property name), but Spring does create these exceptions without a target type.
    private fun typeMismatchWithoutTargetType(name: String): TypeMismatchException =
        TypeMismatchException::class.java.getConstructor(PropertyChangeEvent::class.java, Class::class.java)
            .newInstance(PropertyChangeEvent(Any(), name, null, "abc"), null)

    private fun emptyBody() = MockHttpInputMessage(ByteArray(0))

    private fun problem(response: ResponseEntity<Any>?): ProblemDetail = response!!.body as ProblemDetail

    // ProblemDetail keeps its extra properties in an untyped map; "errors" holds the List<FieldViolation> the handler
    // put there.
    @Suppress("UNCHECKED_CAST")
    private fun errors(response: ResponseEntity<Any>?): List<FieldViolation> =
        problem(response).properties!!["errors"] as List<FieldViolation>

    /** A body shape with a number, to make Jackson fail on a value of the wrong type. */
    data class Counter(val count: Int)
}
