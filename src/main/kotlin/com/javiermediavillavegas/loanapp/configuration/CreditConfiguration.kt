package com.javiermediavillavegas.loanapp.configuration

import com.javiermediavillavegas.loanapp.domain.model.MaxActiveLoans
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** Creates what the domain needs from [CreditProperties], as the domain does not read properties. */
@Configuration(proxyBeanMethods = false)
class CreditConfiguration {

    @Bean
    fun maxActiveLoans(properties: CreditProperties): MaxActiveLoans = MaxActiveLoans(properties.maxActiveLoans)
}
