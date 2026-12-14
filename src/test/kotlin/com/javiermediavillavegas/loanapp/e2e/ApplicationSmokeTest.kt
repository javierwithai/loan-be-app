package com.javiermediavillavegas.loanapp.e2e

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.HttpStatus
import org.springframework.web.client.RestClient

/**
 * End-to-end smoke test: proves the end-to-end setup works. The whole app starts on a real port against the
 * TestContainers MySQL (so Flyway ran), and a real HTTP call through the context path gets an answer.
 */
@EndToEndTest
class ApplicationSmokeTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    @Value("\${app.api-docs.title}")
    private lateinit var apiTitle: String

    @Test
    fun servesTheApiDocumentationOverHttp() {
        val client = RestClient.create("http://localhost:$port$contextPath")

        val response = client.get().uri("/v3/api-docs").retrieve().toEntity(String::class.java)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).contains("\"title\":\"$apiTitle\"")
    }
}
