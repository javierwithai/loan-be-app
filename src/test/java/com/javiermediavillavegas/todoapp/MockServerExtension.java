package com.javiermediavillavegas.todoapp;

import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.mockserver.client.MockServerClient;
import org.testcontainers.mockserver.MockServerContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Runs the MockServer container shared by the whole test suite and prepares it for each test. Used through
 * {@link MockServerTest}.
 *
 * <ul>
 *   <li>The container starts the first time a test needs it and is reused by every later test. TestContainers
 *       removes it when the test JVM exits.</li>
 *   <li>Before each test, MockServer is reset: no expectations and no recorded requests are left from earlier
 *       tests.</li>
 *   <li>Tests receive a {@link MockServerConnection} as a constructor or method parameter.</li>
 *   <li>The image version is the MockServer client's version, so server and client always match.</li>
 *   <li>A request that matches no expectation gets 404 (proxying unmatched requests is turned off).</li>
 * </ul>
 */
public class MockServerExtension implements BeforeEachCallback, ParameterResolver {

    private static final DockerImageName IMAGE = DockerImageName.parse("mockserver/mockserver")
            .withTag(MockServerClient.class.getPackage().getImplementationVersion());

    @Override
    public void beforeEach(ExtensionContext context) {
        Shared.CONNECTION.client().reset();
    }

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return parameterContext.getParameter().getType() == MockServerConnection.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return Shared.CONNECTION;
    }

    /** Holder idiom: the container starts once, on first use, and only if some test needs it. */
    private static final class Shared {

        private static final MockServerConnection CONNECTION = start();

        private static MockServerConnection start() {
            // By default MockServer tries to proxy requests that match no expectation, and answers 502 when that
            // fails. Turned off so an unexpected call gets a plain 404 instead of looking like a broken upstream.
            MockServerContainer container = new MockServerContainer(IMAGE)
                    .withEnv("MOCKSERVER_ATTEMPT_TO_PROXY_IF_NO_MATCHING_EXPECTATION", "false");
            container.start();
            MockServerClient client = new MockServerClient(container.getHost(), container.getServerPort());
            return new MockServerConnection(client, container.getEndpoint());
        }
    }
}
