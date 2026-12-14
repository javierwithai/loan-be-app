package com.javiermediavillavegas.loanapp.repository.smokehttp

import com.javiermediavillavegas.loanapp.MockServerConnection
import com.javiermediavillavegas.loanapp.MockServerTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockserver.model.HttpRequest
import org.mockserver.model.HttpResponse
import org.mockserver.model.MediaType
import org.springframework.http.HttpStatus
import org.springframework.web.client.RestClient

/**
 * MockServer smoke test: proves MockServer is set up in the project. An expectation is recorded (request ->
 * response), that request is made with Spring's RestClient, and the response is checked. The full list of cases in
 * TESTING.md (TEST DESIGN) belongs to each real repository, not here.
 */
@MockServerTest
class MockServerSmokeTest {

    @Test
    fun answersARecordedRequestWithItsRecordedResponse(mockServer: MockServerConnection) {
        mockServer.client
            .`when`(HttpRequest.request().withMethod("GET").withPath("/smoke-items/1"))
            .respond(
                HttpResponse.response()
                    .withStatusCode(200)
                    .withContentType(MediaType.APPLICATION_JSON)
                    .withBody("{ \"id\": 1, \"name\": \"smoke\" }")
            )

        val response = RestClient.create(mockServer.baseUrl)
            .get().uri("/smoke-items/1")
            .retrieve()
            .toEntity(SmokeItem::class.java)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isEqualTo(SmokeItem(1, "smoke"))
    }

    /** The shape of the recorded JSON response. */
    data class SmokeItem(val id: Long, val name: String)
}
