package com.javiermediavillavegas.todoapp.controller;

import com.javiermediavillavegas.todoapp.controller.validator.FieldViolation;
import java.beans.PropertyChangeEvent;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.context.request.ServletWebRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Unit test (no Spring) of the paths of {@link ApiExceptionHandler} that requests in the slice tests do not reach:
 * request errors handed back to Spring (which keep no "code"), unusual causes of an unreadable body, the messages for
 * non-numeric types, and the request id in the 500 body. The handler is called directly with each exception.
 */
class ApiExceptionHandlerFallbacksTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final ServletWebRequest webRequest = new ServletWebRequest(request, new MockHttpServletResponse());

    @Test
    void handsOtherBindingErrorsBackToSpringWithoutCode() {
        ResponseEntity<Object> response = handler.handleServletRequestBindingException(
                new ServletRequestBindingException("Missing cookie 'session'"),
                new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);

        assertThat(problem(response).getStatus()).isEqualTo(400);
        assertThat(problem(response).getProperties()).isNull();
    }

    @Test
    void handsTypeErrorsWithoutANameBackToSpringWithoutCode() {
        ResponseEntity<Object> response = handler.handleTypeMismatch(
                new TypeMismatchException("abc", Long.class), new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);

        assertThat(problem(response).getStatus()).isEqualTo(400);
        assertThat(problem(response).getProperties()).isNull();
    }

    @Test
    void reportsANamedTypeErrorOnANumberAsMustBeANumber() {
        ResponseEntity<Object> response = handler.handleTypeMismatch(
                typeMismatch("page", Integer.class), new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);

        assertThat(errors(response)).containsExactly(
                new FieldViolation("page", FieldViolation.Code.INVALID, "Must be a number."));
    }

    @Test
    void reportsATypeErrorOnANonNumberAsAnInvalidValue() {
        ResponseEntity<Object> response = handler.handleTypeMismatch(
                typeMismatch("from", LocalDate.class), new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);

        assertThat(errors(response)).containsExactly(
                new FieldViolation("from", FieldViolation.Code.INVALID, "Has an invalid value."));
    }

    @Test
    void reportsATypeErrorWithoutTargetTypeAsAnInvalidValue() {
        ResponseEntity<Object> response = handler.handleTypeMismatch(
                typeMismatch("from", null), new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);

        assertThat(errors(response)).containsExactly(
                new FieldViolation("from", FieldViolation.Code.INVALID, "Has an invalid value."));
    }

    @Test
    void reportsAnUnreadableBodyWithANonJacksonCauseAsMalformed() {
        HttpMessageNotReadableException unreadable = new HttpMessageNotReadableException(
                "Could not read body", new IllegalStateException("broken stream"), emptyBody());

        ResponseEntity<Object> response = handler.handleHttpMessageNotReadable(
                unreadable, new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);

        assertThat(errors(response)).containsExactly(
                new FieldViolation("<body>", FieldViolation.Code.MALFORMED, "Request body is not valid JSON."));
    }

    @Test
    void findsTheJacksonCauseDeeperInTheCauseChain() {
        JacksonException wrongType = catchThrowableOfType(JacksonException.class,
                () -> JsonMapper.builder().build().readValue("{ \"count\": \"many\" }", Counter.class));
        HttpMessageNotReadableException unreadable = new HttpMessageNotReadableException(
                "Could not read body", new IllegalStateException("wrapped", wrongType), emptyBody());

        ResponseEntity<Object> response = handler.handleHttpMessageNotReadable(
                unreadable, new HttpHeaders(), HttpStatus.BAD_REQUEST, webRequest);

        assertThat(errors(response)).containsExactly(
                new FieldViolation("count", FieldViolation.Code.INVALID, "Has an invalid value."));
    }

    @Test
    void includesTheRequestIdInTheUnexpectedErrorBody() {
        request.setAttribute(RequestIdFilter.ATTRIBUTE, "123e4567-e89b-12d3-a456-426614174000");

        ProblemDetail problem = handler.unexpected(new IllegalStateException("Failing on purpose"), request);

        assertThat(problem.getProperties())
                .containsEntry("code", "INTERNAL_ERROR")
                .containsEntry("requestId", "123e4567-e89b-12d3-a456-426614174000");
    }

    private static TypeMismatchException typeMismatch(String name, Class<?> requiredType) {
        return new TypeMismatchException(new PropertyChangeEvent(new Object(), name, null, "abc"), requiredType);
    }

    private static MockHttpInputMessage emptyBody() {
        return new MockHttpInputMessage(new byte[0]);
    }

    private static ProblemDetail problem(ResponseEntity<Object> response) {
        return (ProblemDetail) response.getBody();
    }

    // ProblemDetail keeps its extra properties in an untyped map; "errors" holds the List<FieldViolation> the handler
    // put there.
    @SuppressWarnings("unchecked")
    private static List<FieldViolation> errors(ResponseEntity<Object> response) {
        return (List<FieldViolation>) problem(response).getProperties().get("errors");
    }

    /** A body shape with a number, to make Jackson fail on a value of the wrong type. */
    record Counter(int count) {
    }
}
