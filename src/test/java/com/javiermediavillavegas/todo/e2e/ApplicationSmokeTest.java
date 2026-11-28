package com.javiermediavillavegas.todo.e2e;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end smoke test: proves the end-to-end setup works. The whole app starts on a real port against the
 * TestContainers MySQL (so Flyway ran), and a real HTTP call through the context path gets an answer.
 */
@EndToEndTest
class ApplicationSmokeTest {

    @LocalServerPort
    private int port;

    @Test
    void servesTheApiDocumentationOverHttp() {
        RestClient client = RestClient.create("http://localhost:" + port + "/todo-app");

        ResponseEntity<String> response = client.get().uri("/v3/api-docs").retrieve().toEntity(String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("\"title\":\"Todo App API\"");
    }
}
