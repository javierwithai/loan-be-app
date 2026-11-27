package com.javiermediavillavegas.todo.controller;

import com.javiermediavillavegas.todo.controller.validator.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * The single place where exceptions become HTTP responses (ARCHITECTURE.md, ERRORS). Bodies are Problem Details
 * (RFC 9457) with our own "code".
 *
 * <p>Extending {@link ResponseEntityExceptionHandler} keeps Spring's own Problem Details for its request errors
 * (malformed JSON, unknown route, wrong HTTP method...); those have no "code".
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ValidationException.class)
    ProblemDetail validationFailed(ValidationException exception) {
        int count = exception.violations().size();
        ProblemDetail problem = problem(ProblemCode.VALIDATION_FAILED,
                "The request has " + count + " invalid " + (count == 1 ? "field." : "fields."));
        problem.setProperty("errors", exception.violations());
        return problem;
    }

    /** Anything nobody planned for. The body never reveals the exception: it may contain internals. */
    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception exception) {
        LOG.error("Unexpected error while handling a request", exception);
        return problem(ProblemCode.INTERNAL_ERROR, "An unexpected error occurred.");
    }

    private static ProblemDetail problem(ProblemCode code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.status(), detail);
        problem.setProperty("code", code.name());
        return problem;
    }
}
