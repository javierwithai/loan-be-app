package com.javiermediavillavegas.loanapp.configuration

import com.javiermediavillavegas.loanapp.controller.RequestIdFilter
import io.micrometer.tracing.Tracer
import java.util.UUID
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered

/**
 * Registers the [RequestIdFilter] (ARCHITECTURE.md, TRACING).
 *
 * Registered here rather than as a component so that web slice tests (`@WebMvcTest`), which have no tracing, do not
 * pick it up. It runs right after Spring's tracing filter (`HIGHEST_PRECEDENCE + 1`), so the request's trace exists
 * when the request id is added to it. Request ids come from [UUID.randomUUID] through a supplier, so tests can
 * replace them (ARCHITECTURE.md, DEPENDENCIES).
 */
@Configuration(proxyBeanMethods = false)
class RequestIdConfiguration {

    @Bean
    fun requestIdFilter(tracer: Tracer): FilterRegistrationBean<RequestIdFilter> {
        val registration = FilterRegistrationBean(RequestIdFilter(tracer, UUID::randomUUID))
        registration.order = Ordered.HIGHEST_PRECEDENCE + 2
        return registration
    }
}
