package com.javiermediavillavegas.loanapp.configuration

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * Creates the authorization components of the domain. They are created here, not by annotations, because the domain
 * does not read properties (ARCHITECTURE.md, CONFIGURATION): the ids come from [AuthorizationProperties].
 */
@Configuration(proxyBeanMethods = false)
class AuthorizationConfiguration {

    @Bean
    fun operatorAuthorization(properties: AuthorizationProperties): OperatorAuthorization =
        OperatorAuthorization(properties.operatorIds)
}
