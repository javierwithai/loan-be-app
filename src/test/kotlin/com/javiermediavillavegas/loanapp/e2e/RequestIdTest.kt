package com.javiermediavillavegas.loanapp.e2e

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.client.RestClient

/**
 * End-to-end test of the request id (ARCHITECTURE.md, TRACING): every request gets its own unique id, even when the
 * caller sends one; it is returned in the X-Request-Id header, written in the request's log lines and included in the
 * 500 body. A test-only controller provides an endpoint that logs a line and one that fails unexpectedly.
 */
@EndToEndTest
@Import(RequestIdTest.RequestIdController::class)
@ExtendWith(OutputCaptureExtension::class)
class RequestIdTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    @Test
    fun everyRequestGetsItsOwnRequestId() {
        val first = requestIdOf(client().get().uri("/request-id-test/log").retrieve().toBodilessEntity())
        val second = requestIdOf(client().get().uri("/request-id-test/log").retrieve().toBodilessEntity())

        assertThat(first).matches(UUID_PATTERN)
        assertThat(second).matches(UUID_PATTERN).isNotEqualTo(first)
    }

    @Test
    fun ignoresARequestIdSentByTheCaller() {
        val response = client().get().uri("/request-id-test/log")
            .header("X-Request-Id", "sent-by-the-caller")
            .retrieve().toBodilessEntity()

        assertThat(requestIdOf(response)).matches(UUID_PATTERN)
    }

    @Test
    fun writesTheRequestIdInTheLogLinesOfTheRequest(output: CapturedOutput) {
        val requestId = requestIdOf(client().get().uri("/request-id-test/log").retrieve().toBodilessEntity())

        assertThat(output.out.lines().filter { line -> line.contains(RequestIdController.LOG_MESSAGE) })
            .singleElement().asString().contains(requestId)
    }

    @Test
    fun includesTheRequestIdInTheUnexpectedErrorBody() {
        val response = client().get().uri("/request-id-test/fail")
            .exchange { _, clientResponse ->
                ResponseEntity.status(clientResponse.statusCode)
                    .headers(clientResponse.headers)
                    .body(clientResponse.bodyTo(String::class.java))
            }

        assertThat(response.statusCode.value()).isEqualTo(500)
        assertThat(response.body).contains("\"requestId\":\"${requestIdOf(response)}\"")
    }

    private fun requestIdOf(response: ResponseEntity<*>): String? = response.headers.getFirst("X-Request-Id")

    private fun client(): RestClient = RestClient.create("http://localhost:$port$contextPath")

    /** Test-only endpoints. Imported only by this test. */
    @RestController
    class RequestIdController {

        @GetMapping("/request-id-test/log")
        fun log() {
            LOG.info(LOG_MESSAGE)
        }

        @GetMapping("/request-id-test/fail")
        fun fail() {
            throw IllegalStateException("Failing on purpose")
        }

        companion object {
            const val LOG_MESSAGE = "Handling a request id test request"

            private val LOG = LoggerFactory.getLogger(RequestIdController::class.java)
        }
    }

    private companion object {
        const val UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
    }
}
