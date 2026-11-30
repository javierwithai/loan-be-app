package com.javiermediavillavegas.todoapp.controller;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice test of how problems with the content of a request that Spring detects before our validators run are
 * answered (ARCHITECTURE.md, ERRORS): always 400 VALIDATION_FAILED, like our validators' errors. A test-only
 * controller declares typed parameters and a typed body, the way real controllers do.
 */
@WebMvcTest
@Import(RequestContentErrorsTest.TypedController.class)
class RequestContentErrorsTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void missingHeaderIsRequired() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks?page=1"))
                .hasStatus(400)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().isStrictlyEqualTo("""
                        {
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "The request has 1 invalid field.",
                          "code": "VALIDATION_FAILED",
                          "errors": [
                            { "field": "Requesting-User-Id", "code": "REQUIRED", "message": "Header is required." }
                          ]
                        }
                        """);
    }

    @Test
    void headerOfTheWrongTypeIsInvalid() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks?page=1").header("Requesting-User-Id", "abc"))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors").isEqualTo(List.of(Map.of(
                        "field", "Requesting-User-Id", "code", "INVALID", "message", "Must be a number.")));
    }

    @Test
    void pathVariableOfTheWrongTypeIsInvalid() {
        assertThat(mvc.get().uri("/request-errors/users/abc/tasks?page=1").header("Requesting-User-Id", "7"))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors").isEqualTo(List.of(Map.of(
                        "field", "userId", "code", "INVALID", "message", "Must be a number.")));
    }

    @Test
    void missingQueryParameterIsRequired() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks").header("Requesting-User-Id", "7"))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors").isEqualTo(List.of(Map.of(
                        "field", "page", "code", "REQUIRED", "message", "Parameter is required.")));
    }

    @Test
    void queryParameterOfTheWrongTypeIsInvalid() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks?page=first").header("Requesting-User-Id", "7"))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors").isEqualTo(List.of(Map.of(
                        "field", "page", "code", "INVALID", "message", "Must be a number.")));
    }

    @Test
    void jsonFieldOfTheWrongTypeIsInvalid() {
        assertThat(mvc.post().uri("/request-errors/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "title": "groceries", "count": "many", "lines": [] }
                        """))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors").isEqualTo(List.of(Map.of(
                        "field", "count", "code", "INVALID", "message", "Has an invalid value.")));
    }

    @Test
    void nestedJsonFieldOfTheWrongTypeIsReportedWithItsPath() {
        assertThat(mvc.post().uri("/request-errors/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "title": "groceries", "count": 1, "lines": [ { "quantity": "two" } ] }
                        """))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors").isEqualTo(List.of(Map.of(
                        "field", "lines[0].quantity", "code", "INVALID", "message", "Has an invalid value.")));
    }

    @Test
    void jsonOfTheWrongShapeIsInvalid() {
        assertThat(mvc.post().uri("/request-errors/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[ 1, 2 ]"))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors").isEqualTo(List.of(Map.of(
                        "field", "<body>", "code", "INVALID", "message", "Has an invalid value.")));
    }

    @Test
    void missingBodyIsRequired() {
        assertThat(mvc.post().uri("/request-errors/orders").contentType(MediaType.APPLICATION_JSON))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors").isEqualTo(List.of(Map.of(
                        "field", "<body>", "code", "REQUIRED", "message", "Request body is required.")));
    }

    @Test
    void validRequestIsNotRejected() {
        assertThat(mvc.get().uri("/request-errors/users/7/tasks?page=1").header("Requesting-User-Id", "7"))
                .hasStatusOk();
    }

    /** Test-only endpoints with typed parameters and body. Nested in the test, so no other context picks it up. */
    @RestController
    @RequestMapping("/request-errors")
    static class TypedController {

        @GetMapping("/users/{userId}/tasks")
        void tasks(@RequestHeader("Requesting-User-Id") long requestingUserId,
                   @PathVariable long userId,
                   @RequestParam int page) {
            // Empty on purpose: only Spring's binding of the header, path variable and parameter is under test.
        }

        @PostMapping("/orders")
        void orders(@RequestBody Order order) {
            // Empty on purpose: only Spring's binding of the JSON body is under test.
        }

        record Order(String title, int count, List<Line> lines) {
        }

        record Line(int quantity) {
        }
    }
}
