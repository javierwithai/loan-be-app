package com.javiermediavillavegas.loanapp.configuration

import com.javiermediavillavegas.loanapp.controller.RequestLogFilter
import java.time.Clock
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered

/**
 * Registers the [RequestLogFilter] (ARCHITECTURE.md, LOGGING) for the API's paths only, so calls to the API
 * documentation are not logged. It runs after the request id filter (`HIGHEST_PRECEDENCE + 2`).
 */
@Configuration(proxyBeanMethods = false)
class RequestLogConfiguration {

    @Bean
    fun requestLogFilter(clock: Clock): FilterRegistrationBean<RequestLogFilter> {
        val registration = FilterRegistrationBean(RequestLogFilter(clock))
        registration.addUrlPatterns("/v1/*")
        registration.order = Ordered.HIGHEST_PRECEDENCE + AFTER_REQUEST_ID
        return registration
    }

    private companion object {
        const val AFTER_REQUEST_ID = 3
    }
}
