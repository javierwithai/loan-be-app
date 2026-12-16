package com.javiermediavillavegas.loanapp.configuration

import com.javiermediavillavegas.loanapp.domain.model.DefaultCreditLimit
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** Creates what the domain needs from [UserProperties], as the domain does not read properties. */
@Configuration(proxyBeanMethods = false)
class UserConfiguration {

    @Bean
    fun defaultCreditLimit(properties: UserProperties): DefaultCreditLimit =
        DefaultCreditLimit(properties.defaultCreditLimit)
}
