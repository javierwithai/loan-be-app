package com.javiermediavillavegas.todoapp.controller;

import com.javiermediavillavegas.todoapp.controller.validator.FieldViolation;
import com.javiermediavillavegas.todoapp.controller.validator.ValidationException;
import java.util.List;
import java.util.Optional;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.StreamReadException;

/**
 * The single place where exceptions become HTTP responses (ARCHITECTURE.md, ERRORS). Bodies are Problem Details
 * (RFC 9457) with our own "code".
 *
 * <p>Extending {@link ResponseEntityExceptionHandler} keeps Spring's own Problem Details for its request errors
 * (unknown route, wrong HTTP method...); those have no "code". The exception are problems with the content of the
 * request that Spring detects before our validators run (missing header or parameter, wrong type, missing or
 * unreadable body): they are answered as VALIDATION_FAILED, like our validators' errors.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** How the request body as a whole is named in a violation (no Java field can be called that). */
    static final String BODY = "<body>";

    @ExceptionHandler(ValidationException.class)
    ProblemDetail validationFailed(ValidationException exception) {
        return validationProblem(exception.violations());
    }

    /**
     * Anything nobody planned for. The body never reveals the exception: it may contain internals. It carries the
     * request id instead (when the {@link RequestIdFilter} set one), so the caller can quote it and we can find the log
     * line.
     */
    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception exception, HttpServletRequest request) {
        LOG.error("Unexpected error while handling a request", exception);
        ProblemDetail problem = problem(ProblemCode.INTERNAL_ERROR, "An unexpected error occurred.");
        if (request.getAttribute(RequestIdFilter.ATTRIBUTE) instanceof String requestId) {
            problem.setProperty("requestId", requestId);
        }
        return problem;
    }

    @Override
    protected ResponseEntity<Object> handleServletRequestBindingException(
            ServletRequestBindingException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (exception instanceof MissingRequestHeaderException missingHeader) {
            return validationFailure(exception, headers, request, new FieldViolation(
                    missingHeader.getHeaderName(), FieldViolation.Code.REQUIRED, "Header is required."));
        }
        return super.handleServletRequestBindingException(exception, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException exception, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        return validationFailure(exception, headers, request, new FieldViolation(
                exception.getParameterName(), FieldViolation.Code.REQUIRED, "Parameter is required."));
    }

    /** A path variable, query parameter or header whose value cannot be converted (e.g. /users/abc/tasks). */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String name = exception instanceof MethodArgumentTypeMismatchException argument
                ? argument.getName()
                : exception.getPropertyName();
        if (name == null) {
            return super.handleTypeMismatch(exception, headers, status, request);
        }
        return validationFailure(exception, headers, request, new FieldViolation(
                name, FieldViolation.Code.INVALID, invalidValueMessage(exception.getRequiredType())));
    }

    /** A body that is missing, is not JSON, or has a value of the wrong type for a field. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        return validationFailure(exception, headers, request, unreadableBodyViolation(exception));
    }

    private static FieldViolation unreadableBodyViolation(HttpMessageNotReadableException exception) {
        Optional<JacksonException> jackson = jacksonCause(exception);
        if (jackson.isEmpty()) {
            // Spring raises it without a cause when a required body is absent.
            return exception.getCause() == null
                    ? new FieldViolation(BODY, FieldViolation.Code.REQUIRED, "Request body is required.")
                    : new FieldViolation(BODY, FieldViolation.Code.MALFORMED, "Request body is not valid JSON.");
        }
        if (jackson.get() instanceof StreamReadException) {
            return new FieldViolation(BODY, FieldViolation.Code.MALFORMED, "Request body is not valid JSON.");
        }
        String path = jsonPath(jackson.get().getPath());
        return new FieldViolation(path.isEmpty() ? BODY : path, FieldViolation.Code.INVALID, "Has an invalid value.");
    }

    private static Optional<JacksonException> jacksonCause(Throwable exception) {
        for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
            if (cause instanceof JacksonException jackson) {
                return Optional.of(jackson);
            }
        }
        return Optional.empty();
    }

    /**
     * The field as the client wrote it in the JSON, e.g. "title" or "items[0].quantity". Jackson gives every step of the
     * path either a property name or, inside an array, an index.
     */
    private static String jsonPath(Iterable<JacksonException.Reference> references) {
        StringBuilder path = new StringBuilder();
        for (JacksonException.Reference reference : references) {
            if (reference.getPropertyName() != null) {
                if (!path.isEmpty()) {
                    path.append('.');
                }
                path.append(reference.getPropertyName());
            } else {
                path.append('[').append(reference.getIndex()).append(']');
            }
        }
        return path.toString();
    }

    private static String invalidValueMessage(Class<?> requiredType) {
        boolean numeric = requiredType != null
                && Number.class.isAssignableFrom(ClassUtils.resolvePrimitiveIfNecessary(requiredType));
        return numeric ? "Must be a number." : "Has an invalid value.";
    }

    // Spring declares handleExceptionInternal as possibly null. Here it always gets a body.
    private @Nullable ResponseEntity<Object> validationFailure(
            Exception exception, HttpHeaders headers, WebRequest request, FieldViolation violation) {
        ProblemDetail problem = validationProblem(List.of(violation));
        return handleExceptionInternal(exception, problem, headers, ProblemCode.VALIDATION_FAILED.status(), request);
    }

    private static ProblemDetail validationProblem(List<FieldViolation> violations) {
        int count = violations.size();
        ProblemDetail problem = problem(ProblemCode.VALIDATION_FAILED,
                "The request has " + count + " invalid " + (count == 1 ? "field." : "fields."));
        problem.setProperty("errors", violations);
        return problem;
    }

    private static ProblemDetail problem(ProblemCode code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.status(), detail);
        problem.setProperty("code", code.name());
        return problem;
    }
}
