package com.javiermediavillavegas.todoapp.repository.smokehttp;

import com.javiermediavillavegas.todoapp.MockServerConnection;
import com.javiermediavillavegas.todoapp.MockServerTest;
import org.junit.jupiter.api.Test;
import org.mockserver.model.HttpRequest;
import org.mockserver.model.HttpResponse;
import org.mockserver.model.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * MockServer smoke test: proves MockServer is set up in the project. An expectation is recorded (request ->
 * response), that request is made with Spring's RestClient, and the response is checked. The full list of cases in
 * TESTING.md (TEST DESIGN) belongs to each real repository, not here.
 */
@MockServerTest
class MockServerSmokeTest {

    @Test
    void answersARecordedRequestWithItsRecordedResponse(MockServerConnection mockServer) {
        mockServer.client()
                .when(HttpRequest.request().withMethod("GET").withPath("/smoke-items/1"))
                .respond(HttpResponse.response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{ \"id\": 1, \"name\": \"smoke\" }"));

        ResponseEntity<SmokeItem> response = RestClient.create(mockServer.baseUrl())
                .get().uri("/smoke-items/1")
                .retrieve()
                .toEntity(SmokeItem.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new SmokeItem(1, "smoke"));
    }

    /** The shape of the recorded JSON response. */
    record SmokeItem(long id, String name) {
    }
}
