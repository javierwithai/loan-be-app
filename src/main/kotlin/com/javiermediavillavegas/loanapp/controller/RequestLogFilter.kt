package com.javiermediavillavegas.loanapp.controller

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import java.time.Clock
import java.time.Duration
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Writes one line for every call to the API, once it has been answered (ARCHITECTURE.md, LOGGING): method, path,
 * status, duration and requesting user. The query string and the bodies are never written.
 *
 * Registered in `configuration`, only for the API's paths and after the tracing and request id filters, so the line
 * carries both ids.
 */
class RequestLogFilter(private val clock: Clock) : OncePerRequestFilter() {

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val start = clock.instant()
        // What the caller gets if something escapes the whole chain.
        var status = HttpStatus.INTERNAL_SERVER_ERROR.value()
        try {
            chain.doFilter(request, response)
            status = response.status
        } finally {
            LOG.info(
                "{} {} answered {} in {} ms, user {}",
                request.method,
                request.requestURI,
                status,
                Duration.between(start, clock.instant()).toMillis(),
                requestingUserForLog(request),
            )
        }
    }

    private companion object {
        val LOG = LoggerFactory.getLogger(RequestLogFilter::class.java)
    }
}
