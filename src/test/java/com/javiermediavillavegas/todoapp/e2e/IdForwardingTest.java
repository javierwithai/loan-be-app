package com.javiermediavillavegas.todoapp.e2e;

import com.javiermediavillavegas.todoapp.MockServerConnection;
import com.javiermediavillavegas.todoapp.MockServerTest;
import org.junit.jupiter.api.Test;
import org.mockserver.model.HttpRequest;
import org.mockserver.model.HttpResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end test of forwarding (ARCHITECTURE.md, TRACING): while handling a request, a call to an external service
 * made with a RestClient from Spring's auto-configured builder carries the request's trace (traceparent) and its
 * request id (X-Request-Id). MockServer stands in for the external service and records what it receives.
 */
@EndToEndTest
@MockServerTest
@Import(IdForwardingTest.CallingController.class)
class IdForwardingTest {

    private static final String INCOMING_TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736";
    private static final String INCOMING_SPAN_ID = "00f067aa0ba902b7";

    @LocalServerPort
    private int port;

    @Value("${server.servlet.context-path}")
    private String contextPath;

    @Test
    void forwardsTheTraceAndTheRequestIdToExternalServices(MockServerConnection mockServer) {
        mockServer.client().when(HttpRequest.request("/downstream")).respond(HttpResponse.response("ok"));

        ResponseEntity<Void> response = RestClient.create("http://localhost:" + port + contextPath)
                .get().uri("/forwarding-test/call?target={target}", mockServer.baseUrl())
                .header("traceparent", "00-" + INCOMING_TRACE_ID + "-" + INCOMING_SPAN_ID + "-01")
                .retrieve().toBodilessEntity();

        HttpRequest[] received = mockServer.client().retrieveRecordedRequests(HttpRequest.request("/downstream"));
        assertThat(received).hasSize(1);
        assertThat(received[0].getFirstHeader("traceparent"))
                .matches("00-" + INCOMING_TRACE_ID + "-[0-9a-f]{16}-01")
                .doesNotContain(INCOMING_SPAN_ID);
        assertThat(received[0].getFirstHeader("X-Request-Id"))
                .isEqualTo(response.getHeaders().getFirst("X-Request-Id"));
    }

    /** Test-only endpoint that calls an external service, the way an HTTP repository does. */
    @RestController
    static class CallingController {

        private final RestClient.Builder restClientBuilder;

        CallingController(RestClient.Builder restClientBuilder) {
            this.restClientBuilder = restClientBuilder;
        }

        @GetMapping("/forwarding-test/call")
        void call(@RequestParam String target) {
            restClientBuilder.baseUrl(target).build().get().uri("/downstream").retrieve().toBodilessEntity();
        }
    }
}
