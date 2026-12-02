package com.niallmccarra.copperfjord.persistence;

import java.time.Clock;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Test-only entry point, so this module's {@code @SpringBootTest}s can start a context with just
 * the persistence layer (JPA, Flyway, the repositories) against Testcontainers Postgres.
 */
@SpringBootApplication
class PersistenceTestApplication {

  /** The app provides the clock; the cache needs one here too. */
  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
