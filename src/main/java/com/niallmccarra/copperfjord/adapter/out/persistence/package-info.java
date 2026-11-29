/**
 * Outbound persistence adapter: JPA entities, Spring Data repositories, JDBC queries and mappers
 * implementing the outbound ports.
 *
 * <p>JPA entities stay in this package and are mapped to and from domain classes. The schema itself
 * is owned by the Flyway migrations in {@code src/main/resources/db/migration}.
 */
package com.niallmccarra.copperfjord.adapter.out.persistence;
