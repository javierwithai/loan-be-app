package com.javiermediavillavegas.todoapp.controller;

import com.javiermediavillavegas.todoapp.controller.validator.FieldViolation;
import com.javiermediavillavegas.todoapp.controller.validator.ValidationException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice test (web layer only, no database) of the error format in ARCHITECTURE.md (ERRORS). A test-only controller
 * throws each kind of exception; the real {@link ApiExceptionHandler} turns it into the response.
 *
 * <p>"type" is absent, which RFC 9457 defines as "about:blank"; Spring leaves it out, for its own errors too.
 */
@WebMvcTest
@Import(ApiExceptionHandlerTest.ThrowingController.class)
class ApiExceptionHandlerTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void validationFailureListsEveryViolation() {
        assertThat(mvc.get().uri("/test-errors/validation"))
                .hasStatus(400)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().isStrictlyEqualTo("""
                        {
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "The request has 2 invalid fields.",
                          "code": "VALIDATION_FAILED",
                          "errors": [
                            { "field": "title", "code": "REQUIRED", "message": "Title is required." },
                            { "field": "Requesting-User-Id", "code": "INVALID", "message": "Must be a number." }
                          ]
                        }
                        """);
    }

    @Test
    void unexpectedErrorHidesTheExceptionDetails() {
        assertThat(mvc.get().uri("/test-errors/unexpected"))
                .hasStatus(500)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().isStrictlyEqualTo("""
                        {
                          "title": "Internal Server Error",
                          "status": 500,
                          "detail": "An unexpected error occurred.",
                          "code": "INTERNAL_ERROR"
                        }
                        """);
    }

    @Test
    void malformedJsonIsAValidationFailure() {
        assertThat(mvc.post().uri("/test-errors/body")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ this is not json"))
                .hasStatus(400)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().isStrictlyEqualTo("""
                        {
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "The request has 1 invalid field.",
                          "code": "VALIDATION_FAILED",
                          "errors": [
                            { "field": "<body>", "code": "MALFORMED", "message": "Request body is not valid JSON." }
                          ]
                        }
                        """);
    }

    @Test
    void unknownRouteIsASpringErrorWithNoCode() {
        assertThat(mvc.get().uri("/no-such-route"))
                .hasStatus(404)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .doesNotHavePath("$.code");
    }

    /** Test-only endpoints that fail on purpose. Nested in the test, so no other test context picks it up. */
    @RestController
    @RequestMapping("/test-errors")
    static class ThrowingController {

        @GetMapping("/validation")
        void validation() {
            throw new ValidationException(List.of(
                    new FieldViolation("title", FieldViolation.Code.REQUIRED, "Title is required."),
                    new FieldViolation("Requesting-User-Id", FieldViolation.Code.INVALID, "Must be a number.")));
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("SECRET: SELECT * FROM users WHERE password = 'x'");
        }

        @PostMapping("/body")
        void body(@RequestBody Body body) {
            // Empty on purpose: only Spring's binding of the JSON body is under test.
        }

        record Body(String name) {
        }
    }
}
