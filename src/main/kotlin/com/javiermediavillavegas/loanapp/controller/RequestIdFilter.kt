package com.javiermediavillavegas.loanapp.controller

import io.micrometer.tracing.Tracer
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import java.util.UUID
import java.util.function.Supplier
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Gives every request its own unique request id (ARCHITECTURE.md, TRACING), even if the caller sent one.
 *
 * - Returned to the caller in the `X-Request-Id` response header.
 * - Kept in the request's context as tracing baggage: it appears in every log line and is forwarded on outgoing
 *   calls, without being passed as a method parameter.
 * - Also stored as the request attribute [ATTRIBUTE], so the exception handler can put it in error bodies.
 *
 * Registered in `configuration`, after the tracing filter, so the request's trace already exists.
 */
class RequestIdFilter(private val tracer: Tracer, private val requestIds: Supplier<UUID>) : OncePerRequestFilter() {

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val requestId = requestIds.get().toString()
        request.setAttribute(ATTRIBUTE, requestId)
        response.setHeader(HEADER, requestId)
        // The baggage only has to be in scope while the rest of the chain handles the request; closing it ends that.
        tracer.createBaggageInScope(HEADER, requestId).use {
            chain.doFilter(request, response)
        }
    }

    companion object {
        /** Header name, and name of the tracing baggage field (configured in application.properties). */
        const val HEADER = "X-Request-Id"

        val ATTRIBUTE: String = RequestIdFilter::class.java.name + ".requestId"
    }
}
