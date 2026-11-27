package com.javiermediavillavegas.todo.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/** Proves the API documentation's general information comes from the {@code todo.api-docs.*} properties. */
class OpenApiConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class, OpenApiConfiguration.class);

    @Test
    void infoComesFromTheProperties() {
        contextRunner
                .withPropertyValues(
                        "todo.api-docs.title=Title",
                        "todo.api-docs.description=Description",
                        "todo.api-docs.version=1.2.3")
                .run(context -> assertThat(context.getBean(OpenAPI.class).getInfo())
                        .isEqualTo(new Info().title("Title").description("Description").version("1.2.3")));
    }
}
