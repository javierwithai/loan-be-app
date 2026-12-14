package com.javiermediavillavegas.loanapp.controller

import io.micrometer.tracing.BaggageInScope
import io.micrometer.tracing.Tracer
import jakarta.servlet.FilterChain
import java.util.UUID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mockingDetails
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse

/** Unit test (no Spring) of [RequestIdFilter], with a fixed request id and a mocked tracer. */
class RequestIdFilterTest {

    private val tracer = mock<Tracer>()
    private val baggage = mock<BaggageInScope>()
    private val filter = RequestIdFilter(tracer) { REQUEST_ID }
    private val request = MockHttpServletRequest()
    private val response = MockHttpServletResponse()

    /** What the rest of the chain saw while it handled the request. */
    private val seenByTheChain = mutableListOf<String>()

    private val chain = FilterChain { chainRequest, _ ->
        seenByTheChain.add(
            "attribute=${chainRequest.getAttribute(RequestIdFilter.ATTRIBUTE)} baggageClosed=${wasClosed(baggage)}"
        )
    }

    @BeforeEach
    fun createsTheBaggageThroughTheTracer() {
        whenever(tracer.createBaggageInScope("X-Request-Id", REQUEST_ID.toString())).thenReturn(baggage)
    }

    @Test
    fun returnsTheRequestIdInTheResponseHeader() {
        filter.doFilter(request, response, chain)

        assertThat(response.getHeader("X-Request-Id")).isEqualTo("123e4567-e89b-12d3-a456-426614174000")
    }

    @Test
    fun replacesARequestIdSentByTheCaller() {
        request.addHeader("X-Request-Id", "sent-by-the-caller")

        filter.doFilter(request, response, chain)

        assertThat(response.getHeader("X-Request-Id")).isEqualTo("123e4567-e89b-12d3-a456-426614174000")
    }

    @Test
    fun passesTheRequestOnWithTheRequestIdAttributeAndOpenBaggage() {
        filter.doFilter(request, response, chain)

        assertThat(seenByTheChain)
            .containsExactly("attribute=123e4567-e89b-12d3-a456-426614174000 baggageClosed=false")
    }

    @Test
    fun closesTheBaggageOnceTheRequestIsHandled() {
        filter.doFilter(request, response, chain)

        verify(baggage).close()
    }

    private fun wasClosed(baggage: BaggageInScope): Boolean =
        mockingDetails(baggage).invocations.any { invocation -> invocation.method.name == "close" }

    private companion object {
        val REQUEST_ID: UUID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
    }
}
