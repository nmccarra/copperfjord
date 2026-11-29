package com.niallmccarra.copperfjord.persistence;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Test-only entry point, so this module's {@code @SpringBootTest}s can start a context with just
 * the persistence layer (JPA, Flyway, the repositories) against Testcontainers Postgres.
 */
@SpringBootApplication
class PersistenceTestApplication {}
