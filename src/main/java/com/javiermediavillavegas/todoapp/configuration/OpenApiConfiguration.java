package com.javiermediavillavegas.todoapp.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * General information of the generated API documentation. The endpoints themselves are documented in the controllers
 * (ARCHITECTURE.md, DOCUMENTATION); this only replaces springdoc's default title and version.
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    @Bean
    public OpenAPI openApi(ApiDocsProperties properties) {
        return new OpenAPI().info(new Info()
                .title(properties.title())
                .description(properties.description())
                .version(properties.version()));
    }
}
