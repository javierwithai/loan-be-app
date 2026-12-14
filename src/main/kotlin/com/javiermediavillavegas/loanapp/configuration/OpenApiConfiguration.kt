package com.javiermediavillavegas.loanapp.configuration

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * General information of the generated API documentation. The endpoints themselves are documented in the controllers
 * (ARCHITECTURE.md, DOCUMENTATION); this only replaces springdoc's default title and version.
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

    @Bean
    fun openApi(properties: ApiDocsProperties): OpenAPI =
        OpenAPI().info(
            Info()
                .title(properties.title)
                .description(properties.description)
                .version(properties.version)
        )
}
