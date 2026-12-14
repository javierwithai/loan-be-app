package com.javiermediavillavegas.loanapp

import org.flywaydb.core.api.Location
import org.springframework.boot.flyway.autoconfigure.FlywayConfigurationCustomizer
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.mysql.MySQLContainer
import org.testcontainers.utility.DockerImageName

/**
 * The MySQL that tests run against, started in Docker by TestContainers.
 *
 * - [ServiceConnection] makes Spring's datasource point at the container, overriding any datasource properties (e.g.
 *   the local profile's Compose MySQL), so tests never touch a developer's database.
 * - The container is a Spring bean: it is created once per Spring test context. Every test that imports this
 *   configuration with the same setup reuses the cached context, so the suite shares one container and Flyway
 *   migrates it only once.
 * - Same image as compose.yaml, so tests run on the same MySQL version as local development.
 */
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

    /**
     * The timeouts stop a startup race from hanging the build: Docker Desktop's port forwarding can accept the
     * driver's connection before MySQL is listening, and without a read timeout the driver then waits forever for
     * MySQL's greeting. With them, such an attempt fails and TestContainers simply tries again until MySQL is ready.
     * Test queries take milliseconds, far below 30 seconds.
     */
    @Bean
    @ServiceConnection
    fun mysqlContainer(): MySQLContainer =
        MySQLContainer(MYSQL_IMAGE)
            .withUrlParam("connectTimeout", "10000")
            .withUrlParam("socketTimeout", "30000")

    /**
     * Adds the test-only migrations on top of the production ones. Done here, not with a property on each test, so
     * every test importing this configuration keeps the same setup and shares the same cached context and container.
     */
    @Bean
    fun testMigrations(): FlywayConfigurationCustomizer =
        FlywayConfigurationCustomizer { configuration ->
            val locations = configuration.locations.map(Location::getDescriptor) + TEST_MIGRATIONS
            configuration.locations(*locations.toTypedArray())
        }

    private companion object {
        val MYSQL_IMAGE: DockerImageName = DockerImageName.parse("mysql:8.4")

        /** Test-only migrations (e.g. the smoke table). Never part of the production schema. */
        const val TEST_MIGRATIONS = "classpath:db/testmigration"
    }
}
