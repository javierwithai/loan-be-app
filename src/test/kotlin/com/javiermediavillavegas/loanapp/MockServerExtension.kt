package com.javiermediavillavegas.loanapp

import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.api.extension.ParameterContext
import org.junit.jupiter.api.extension.ParameterResolver
import org.mockserver.client.MockServerClient
import org.testcontainers.mockserver.MockServerContainer
import org.testcontainers.utility.DockerImageName

/**
 * Runs the MockServer container shared by the whole test suite and prepares it for each test. Used through
 * [MockServerTest].
 *
 * - The container starts the first time a test needs it and is reused by every later test. TestContainers removes
 *   it when the test JVM exits.
 * - Before each test, MockServer is reset: no expectations and no recorded requests are left from earlier tests.
 * - Tests receive a [MockServerConnection] as a constructor or method parameter.
 * - The image version is the MockServer client's version, so server and client always match.
 * - A request that matches no expectation gets 404 (proxying unmatched requests is turned off).
 */
class MockServerExtension : BeforeEachCallback, ParameterResolver {

    override fun beforeEach(context: ExtensionContext) {
        Shared.CONNECTION.client.reset()
    }

    override fun supportsParameter(parameterContext: ParameterContext, extensionContext: ExtensionContext): Boolean =
        parameterContext.parameter.type == MockServerConnection::class.java

    override fun resolveParameter(parameterContext: ParameterContext, extensionContext: ExtensionContext): Any =
        Shared.CONNECTION

    /** Holder idiom: the container starts once, on first use, and only if some test needs it. */
    private object Shared {

        private val IMAGE = DockerImageName.parse("mockserver/mockserver")
            .withTag(MockServerClient::class.java.`package`.implementationVersion)

        val CONNECTION: MockServerConnection = start()

        private fun start(): MockServerConnection {
            // By default MockServer tries to proxy requests that match no expectation, and answers 502 when that
            // fails. Turned off so an unexpected call gets a plain 404 instead of looking like a broken upstream.
            val container = MockServerContainer(IMAGE)
                .withEnv("MOCKSERVER_ATTEMPT_TO_PROXY_IF_NO_MATCHING_EXPECTATION", "false")
            container.start()
            val client = MockServerClient(container.host, container.serverPort)
            return MockServerConnection(client, container.endpoint)
        }
    }
}
