package com.javiermediavillavegas.todo;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * The MySQL that tests run against, started in Docker by TestContainers.
 *
 * <ul>
 *   <li>{@link ServiceConnection} makes Spring's datasource point at the container, overriding any datasource
 *       properties (e.g. the local profile's Compose MySQL), so tests never touch a developer's database.</li>
 *   <li>The container is a Spring bean: it is created once per Spring test context. Every test that imports this
 *       configuration with the same setup reuses the cached context, so the suite shares one container and Flyway
 *       migrates it only once.</li>
 *   <li>Same image as compose.yaml, so tests run on the same MySQL version as local development.</li>
 * </ul>
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    static final DockerImageName MYSQL_IMAGE = DockerImageName.parse("mysql:8.4");

    @Bean
    @ServiceConnection
    MySQLContainer mysqlContainer() {
        return new MySQLContainer(MYSQL_IMAGE);
    }
}
