package com.javiermediavillavegas.loanapp.e2e

import io.micrometer.tracing.Tracer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.client.RestClient

/**
 * End-to-end test of the trace id (ARCHITECTURE.md, TRACING): an incoming traceparent is continued, a request
 * without one gets a new unique trace id, and the trace id is in the log lines written while handling the request.
 * A test-only endpoint logs a line and answers the trace id it sees.
 */
@EndToEndTest
@Import(TracingTest.TraceController::class)
@ExtendWith(OutputCaptureExtension::class)
class TracingTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    @Test
    fun continuesTheTraceOfAnIncomingTraceparent() {
        val traceId = client().get().uri("/tracing-test/trace-id")
            .header("traceparent", INCOMING_TRACEPARENT)
            .retrieve().body(String::class.java)

        assertThat(traceId).isEqualTo(INCOMING_TRACE_ID)
    }

    @Test
    fun startsANewUniqueTraceWhenNoneComesIn() {
        val first = client().get().uri("/tracing-test/trace-id").retrieve().body(String::class.java)
        val second = client().get().uri("/tracing-test/trace-id").retrieve().body(String::class.java)

        assertThat(first).matches("[0-9a-f]{32}").isNotEqualTo("0".repeat(32))
        assertThat(second).matches("[0-9a-f]{32}").isNotEqualTo(first)
    }

    @Test
    fun writesTheTraceIdInTheLogLinesOfTheRequest(output: CapturedOutput) {
        client().get().uri("/tracing-test/trace-id")
            .header("traceparent", INCOMING_TRACEPARENT)
            .retrieve().toBodilessEntity()

        assertThat(output.out.lines().filter { line -> line.contains(TraceController.LOG_MESSAGE) })
            .singleElement().asString().contains(INCOMING_TRACE_ID)
    }

    private fun client(): RestClient = RestClient.create("http://localhost:$port$contextPath")

    /** Test-only endpoint: logs a line and answers the current trace id. Imported only by this test. */
    @RestController
    class TraceController(private val tracer: Tracer) {

        @GetMapping("/tracing-test/trace-id")
        fun traceId(): String {
            LOG.info(LOG_MESSAGE)
            return tracer.currentSpan()!!.context().traceId()
        }

        companion object {
            const val LOG_MESSAGE = "Handling a tracing test request"

            private val LOG = LoggerFactory.getLogger(TraceController::class.java)
        }
    }

    private companion object {
        const val INCOMING_TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736"
        const val INCOMING_TRACEPARENT = "00-$INCOMING_TRACE_ID-00f067aa0ba902b7-01"
    }
}
