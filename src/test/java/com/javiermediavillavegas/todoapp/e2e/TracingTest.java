package com.javiermediavillavegas.todoapp.e2e;

import io.micrometer.tracing.Tracer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end test of the trace id (ARCHITECTURE.md, TRACING): an incoming traceparent is continued, a request
 * without one gets a new unique trace id, and the trace id is in the log lines written while handling the request.
 * A test-only endpoint logs a line and answers the trace id it sees.
 */
@EndToEndTest
@Import(TracingTest.TraceController.class)
@ExtendWith(OutputCaptureExtension.class)
class TracingTest {

    private static final String INCOMING_TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736";
    private static final String INCOMING_TRACEPARENT = "00-" + INCOMING_TRACE_ID + "-00f067aa0ba902b7-01";

    @LocalServerPort
    private int port;

    @Value("${server.servlet.context-path}")
    private String contextPath;

    @Test
    void continuesTheTraceOfAnIncomingTraceparent() {
        String traceId = client().get().uri("/tracing-test/trace-id")
                .header("traceparent", INCOMING_TRACEPARENT)
                .retrieve().body(String.class);

        assertThat(traceId).isEqualTo(INCOMING_TRACE_ID);
    }

    @Test
    void startsANewUniqueTraceWhenNoneComesIn() {
        String first = client().get().uri("/tracing-test/trace-id").retrieve().body(String.class);
        String second = client().get().uri("/tracing-test/trace-id").retrieve().body(String.class);

        assertThat(first).matches("[0-9a-f]{32}").isNotEqualTo("0".repeat(32));
        assertThat(second).matches("[0-9a-f]{32}").isNotEqualTo(first);
    }

    @Test
    void writesTheTraceIdInTheLogLinesOfTheRequest(CapturedOutput output) {
        client().get().uri("/tracing-test/trace-id")
                .header("traceparent", INCOMING_TRACEPARENT)
                .retrieve().toBodilessEntity();

        assertThat(output.getOut().lines().filter(line -> line.contains(TraceController.LOG_MESSAGE)))
                .singleElement().asString().contains(INCOMING_TRACE_ID);
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port + contextPath);
    }

    /** Test-only endpoint: logs a line and answers the current trace id. Imported only by this test. */
    @RestController
    static class TraceController {

        static final String LOG_MESSAGE = "Handling a tracing test request";

        private static final Logger LOG = LoggerFactory.getLogger(TraceController.class);

        private final Tracer tracer;

        TraceController(Tracer tracer) {
            this.tracer = tracer;
        }

        @GetMapping("/tracing-test/trace-id")
        String traceId() {
            LOG.info(LOG_MESSAGE);
            return tracer.currentSpan().context().traceId();
        }
    }
}
