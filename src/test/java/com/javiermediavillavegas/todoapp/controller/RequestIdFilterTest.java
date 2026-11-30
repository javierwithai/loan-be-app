package com.javiermediavillavegas.todoapp.controller;

import io.micrometer.tracing.BaggageInScope;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.FilterChain;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test (no Spring) of {@link RequestIdFilter}, with a fixed request id and a mocked tracer. */
class RequestIdFilterTest {

    private static final UUID REQUEST_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private final Tracer tracer = mock(Tracer.class);
    private final BaggageInScope baggage = mock(BaggageInScope.class);
    private final RequestIdFilter filter = new RequestIdFilter(tracer, () -> REQUEST_ID);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    /** What the rest of the chain saw while it handled the request. */
    private final List<String> seenByTheChain = new ArrayList<>();

    private final FilterChain chain = (chainRequest, chainResponse) -> seenByTheChain.add(
            "attribute=" + chainRequest.getAttribute(RequestIdFilter.ATTRIBUTE)
                    + " baggageClosed=" + wasClosed(baggage));

    @BeforeEach
    void createsTheBaggageThroughTheTracer() {
        when(tracer.createBaggageInScope("X-Request-Id", REQUEST_ID.toString())).thenReturn(baggage);
    }

    @Test
    void returnsTheRequestIdInTheResponseHeader() throws Exception {
        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("X-Request-Id")).isEqualTo("123e4567-e89b-12d3-a456-426614174000");
    }

    @Test
    void replacesARequestIdSentByTheCaller() throws Exception {
        request.addHeader("X-Request-Id", "sent-by-the-caller");

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("X-Request-Id")).isEqualTo("123e4567-e89b-12d3-a456-426614174000");
    }

    @Test
    void passesTheRequestOnWithTheRequestIdAttributeAndOpenBaggage() throws Exception {
        filter.doFilter(request, response, chain);

        assertThat(seenByTheChain)
                .containsExactly("attribute=123e4567-e89b-12d3-a456-426614174000 baggageClosed=false");
    }

    @Test
    void closesTheBaggageOnceTheRequestIsHandled() throws Exception {
        filter.doFilter(request, response, chain);

        verify(baggage).close();
    }

    private static boolean wasClosed(BaggageInScope baggage) {
        return mockingDetails(baggage).getInvocations().stream()
                .anyMatch(invocation -> invocation.getMethod().getName().equals("close"));
    }
}
