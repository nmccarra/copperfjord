package com.niallmccarra.copperfjord.persistence;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.containers.wait.strategy.WaitAllStrategy;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** Real Postgres for tests, in Docker. Same major version as compose.yaml and production. */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgresContainer() {
    return new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"))
        // Wait for Postgres to be ready AND for its port to be reachable from the host. Some
        // Docker setups (Colima, Rancher Desktop) forward ports a moment after the container
        // starts, so the default log-only check lets Flyway connect too early.
        .waitingFor(
            new WaitAllStrategy()
                .withStrategy(
                    Wait.forLogMessage(".*database system is ready to accept connections.*\\s", 2))
                .withStrategy(Wait.forListeningPort()));
  }
}
