package com.javiermediavillavegas.todoapp.configuration;

import com.javiermediavillavegas.todoapp.controller.RequestIdFilter;
import io.micrometer.tracing.Tracer;
import java.util.UUID;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Registers the {@link RequestIdFilter} (ARCHITECTURE.md, TRACING).
 *
 * <p>Registered here rather than as a component so that web slice tests ({@code @WebMvcTest}), which have no tracing,
 * do not pick it up. It runs right after Spring's tracing filter ({@code HIGHEST_PRECEDENCE + 1}), so the request's
 * trace exists when the request id is added to it. Request ids come from {@link UUID#randomUUID()} through a
 * supplier, so tests can replace them (ARCHITECTURE.md, DEPENDENCIES).
 */
@Configuration(proxyBeanMethods = false)
public class RequestIdConfiguration {

    @Bean
    public FilterRegistrationBean<RequestIdFilter> requestIdFilter(Tracer tracer) {
        FilterRegistrationBean<RequestIdFilter> registration =
                new FilterRegistrationBean<>(new RequestIdFilter(tracer, UUID::randomUUID));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 2);
        return registration;
    }
}
