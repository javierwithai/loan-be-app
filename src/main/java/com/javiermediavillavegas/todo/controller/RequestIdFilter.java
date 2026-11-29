package com.javiermediavillavegas.todo.controller;

import io.micrometer.tracing.BaggageInScope;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives every request its own unique request id (ARCHITECTURE.md, TRACING), even if the caller sent one.
 *
 * <ul>
 *   <li>Returned to the caller in the {@value #HEADER} response header.</li>
 *   <li>Kept in the request's context as tracing baggage: it appears in every log line and is forwarded on outgoing
 *       calls, without being passed as a method parameter.</li>
 *   <li>Also stored as the request attribute {@value #ATTRIBUTE}, so the exception handler can put it in error
 *       bodies.</li>
 * </ul>
 *
 * <p>Registered in {@code configuration}, after the tracing filter, so the request's trace already exists.
 */
public class RequestIdFilter extends OncePerRequestFilter {

    /** Header name, and name of the tracing baggage field (configured in application.properties). */
    public static final String HEADER = "X-Request-Id";

    public static final String ATTRIBUTE = RequestIdFilter.class.getName() + ".requestId";

    private final Tracer tracer;
    private final Supplier<UUID> requestIds;

    public RequestIdFilter(Tracer tracer, Supplier<UUID> requestIds) {
        this.tracer = tracer;
        this.requestIds = requestIds;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = requestIds.get().toString();
        request.setAttribute(ATTRIBUTE, requestId);
        response.setHeader(HEADER, requestId);
        // The baggage only has to be in scope while the rest of the chain handles the request; closing it ends that.
        try (BaggageInScope _ = tracer.createBaggageInScope(HEADER, requestId)) {
            chain.doFilter(request, response);
        }
    }
}
