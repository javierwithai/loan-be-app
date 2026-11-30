package com.javiermediavillavegas.todoapp.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * What the API documentation says about the API itself (title, description, version), from {@code app.api-docs.*}.
 *
 * @param title       shown at the top of Swagger UI
 * @param description one-line summary of the API
 * @param version     the build's version (filled in from the Maven project version)
 */
@ConfigurationProperties("app.api-docs")
public record ApiDocsProperties(String title, String description, String version) {
}
