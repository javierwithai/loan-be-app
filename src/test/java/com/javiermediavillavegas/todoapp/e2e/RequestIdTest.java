package com.javiermediavillavegas.todoapp.e2e;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end test of the request id (ARCHITECTURE.md, TRACING): every request gets its own unique id, even when the
 * caller sends one; it is returned in the X-Request-Id header, written in the request's log lines and included in the
 * 500 body. A test-only controller provides an endpoint that logs a line and one that fails unexpectedly.
 */
@EndToEndTest
@Import(RequestIdTest.RequestIdController.class)
@ExtendWith(OutputCaptureExtension.class)
class RequestIdTest {

    private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

    @LocalServerPort
    private int port;

    @Value("${server.servlet.context-path}")
    private String contextPath;

    @Test
    void everyRequestGetsItsOwnRequestId() {
        String first = requestIdOf(client().get().uri("/request-id-test/log").retrieve().toBodilessEntity());
        String second = requestIdOf(client().get().uri("/request-id-test/log").retrieve().toBodilessEntity());

        assertThat(first).matches(UUID_PATTERN);
        assertThat(second).matches(UUID_PATTERN).isNotEqualTo(first);
    }

    @Test
    void ignoresARequestIdSentByTheCaller() {
        ResponseEntity<Void> response = client().get().uri("/request-id-test/log")
                .header("X-Request-Id", "sent-by-the-caller")
                .retrieve().toBodilessEntity();

        assertThat(requestIdOf(response)).matches(UUID_PATTERN);
    }

    @Test
    void writesTheRequestIdInTheLogLinesOfTheRequest(CapturedOutput output) {
        String requestId = requestIdOf(client().get().uri("/request-id-test/log").retrieve().toBodilessEntity());

        assertThat(output.getOut().lines().filter(line -> line.contains(RequestIdController.LOG_MESSAGE)))
                .singleElement().asString().contains(requestId);
    }

    @Test
    void includesTheRequestIdInTheUnexpectedErrorBody() {
        ResponseEntity<String> response = client().get().uri("/request-id-test/fail")
                .exchange((request, clientResponse) -> ResponseEntity.status(clientResponse.getStatusCode())
                        .headers(clientResponse.getHeaders())
                        .body(clientResponse.bodyTo(String.class)));

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody()).contains("\"requestId\":\"" + requestIdOf(response) + "\"");
    }

    private static String requestIdOf(ResponseEntity<?> response) {
        return response.getHeaders().getFirst("X-Request-Id");
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port + contextPath);
    }

    /** Test-only endpoints. Imported only by this test. */
    @RestController
    static class RequestIdController {

        static final String LOG_MESSAGE = "Handling a request id test request";

        private static final Logger LOG = LoggerFactory.getLogger(RequestIdController.class);

        @GetMapping("/request-id-test/log")
        void log() {
            LOG.info(LOG_MESSAGE);
        }

        @GetMapping("/request-id-test/fail")
        void fail() {
            throw new IllegalStateException("Failing on purpose");
        }
    }
}
