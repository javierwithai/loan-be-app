package com.javiermediavillavegas.loanapp.configuration

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner

/** Proves the API documentation's general information comes from the `app.api-docs.*` properties. */
class OpenApiConfigurationTest {

    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(PropertiesConfiguration::class.java, OpenApiConfiguration::class.java)

    @Test
    fun infoComesFromTheProperties() {
        contextRunner
            .withPropertyValues(
                "app.api-docs.title=Title",
                "app.api-docs.description=Description",
                "app.api-docs.version=1.2.3",
            )
            .run { context ->
                assertThat(context.getBean(OpenAPI::class.java).info)
                    .isEqualTo(Info().title("Title").description("Description").version("1.2.3"))
            }
    }
}
