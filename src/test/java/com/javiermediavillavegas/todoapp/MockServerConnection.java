package com.javiermediavillavegas.todoapp;

import org.mockserver.client.MockServerClient;

/**
 * What a {@link MockServerTest} receives: the client to set expectations and verify requests, and the base URL the
 * code under test must call.
 *
 * @param client  sets expectations ("when this request arrives, answer this") and verifies received requests
 * @param baseUrl e.g. {@code http://localhost:32771}; point the repository's base URL property at it
 */
public record MockServerConnection(MockServerClient client, String baseUrl) {
}
