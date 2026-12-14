package com.javiermediavillavegas.loanapp.configuration

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * What the API documentation says about the API itself (title, description, version), from `app.api-docs.*`.
 *
 * @param title shown at the top of Swagger UI
 * @param description one-line summary of the API
 * @param version the build's version (filled in from the Maven project version)
 *
 * The values have defaults because Spring creates this class even in a context where no `app.api-docs.*` property is
 * set (e.g. a test with a minimal context).
 */
@ConfigurationProperties("app.api-docs")
data class ApiDocsProperties(
    val title: String = "",
    val description: String = "",
    val version: String = "",
)
