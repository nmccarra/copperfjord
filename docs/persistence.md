# Persistence: PostgreSQL, Flyway, JPA and JDBC

## What it is

- **PostgreSQL 18** is the database.
- **Flyway** applies versioned SQL migrations to it at startup.
- **Spring Data JPA** with **Hibernate** maps the `sensor` table to an entity.
- **Spring's `JdbcTemplate`** runs the hand-written SQL for readings and statistics.

## Why it was chosen

- **Postgres computes MIN, MAX, SUM and AVG in SQL**, so a 31-day query returns one row per sensor and metric instead of loading raw readings into memory. It stores `timestamptz` natively and has a clear path to partitioning or TimescaleDB as data grows.
- **Flyway** keeps the schema in plain, versioned SQL files that are reviewed like code, and every environment gets the same schema in the same order.
- **JPA for sensors:** simple entity CRUD, where Spring Data saves the boilerplate.
- **JDBC for readings and statistics:** Hibernate can't batch inserts into a table with database-generated IDs, and the statistics query is clearer as SQL than as JPQL or the Criteria API.

## How it's wired in

| Where | What |
|---|---|
| [`persistence/build.gradle.kts`](../persistence/build.gradle.kts) | The Data JPA and Flyway starters, Flyway's Postgres support, and the Postgres driver (runtime only). |
| [`db/migration/`](../persistence/src/main/resources/db/migration) | Flyway migrations, named `V<n>__<description>.sql`. Spring Boot runs Flyway on startup, before Hibernate. |
| [`V1__create_sensor_and_metric_reading.sql`](../persistence/src/main/resources/db/migration/V1__create_sensor_and_metric_reading.sql) | The `sensor` table, the tall `metric_reading` table (one row per metric value) and its `(sensor_id, metric_type, recorded_at)` index. |
| [`SensorEntity`](../persistence/src/main/java/com/niallmccarra/copperfjord/persistence/SensorEntity.java), [`JpaSensorRepository`](../persistence/src/main/java/com/niallmccarra/copperfjord/persistence/JpaSensorRepository.java) | The JPA entity, and the implementation of `core`'s `SensorRepository`, which maps between entities and domain records. |
| [`JdbcReadingRepository`](../persistence/src/main/java/com/niallmccarra/copperfjord/persistence/JdbcReadingRepository.java) | Batch-inserts readings in chunks of 500, in one transaction. |
| [`JdbcMetricStatisticsRepository`](../persistence/src/main/java/com/niallmccarra/copperfjord/persistence/JdbcMetricStatisticsRepository.java), [`metric-statistics.sql`](../persistence/src/main/resources/sql/metric-statistics.sql) | Computes every statistic in one pass, with the SQL kept in its own file. |
| [`app/.../application.properties`](../app/src/main/resources/application.properties) | `ddl-auto=validate`, `open-in-view=false` and UTC timestamps. The persistence module's tests use the same settings. |

Connection settings aren't in any properties file: locally, Spring Boot's Docker Compose support supplies them, and in tests, Testcontainers does (see [local development](local-development.md)).

## Caching statistics

Statistics queries are cached in process with **Caffeine**. Two decorators in `persistence` wrap the JDBC repositories, so neither the use case nor the SQL knows about the cache:

| Class | Does |
|---|---|
| [`CachingMetricStatisticsRepository`](../persistence/src/main/java/com/niallmccarra/copperfjord/persistence/CachingMetricStatisticsRepository.java) | Answers from the cache, or runs the SQL and caches the result. |
| [`EvictingReadingRepository`](../persistence/src/main/java/com/niallmccarra/copperfjord/persistence/EvictingReadingRepository.java) | Stores readings, then evicts the cached results they change. |
| [`MetricStatisticsCache`](../persistence/src/main/java/com/niallmccarra/copperfjord/persistence/MetricStatisticsCache.java) | The cache itself, and the rules below. |

Both are `@Primary`, so the use cases and the fixture loader get them. The JDBC classes are still beans, which their own tests use directly.

The rules:
- **The key is the query.** `MetricQuery` holds its sensors and metrics as sets, so the same query written in another order hits the same entry.
- **Only ranges that ended more than the lateness window ago are cached** (1 hour by default). Results for recent ranges still change as readings arrive, so the default "last 24 hours" query is never cached.
- **A late reading evicts** every cached entry for its sensor, or for all sensors, whose range covers its time. Eviction waits for the transaction to commit, so a query running meanwhile can't cache the old result again. Readings are summarised per sensor first, so bulk inserts (the fixtures) cost one pass over the cache, though they may evict a little more than strictly needed.
- **Entries expire after 1 hour** as a safety net, and at most 10,000 are kept.

Settings, under `copperfjord.cache.metric-statistics.*`: `lateness` (1h), `ttl` (1h), `maximum-size` (10000).

Caffeine is used directly rather than through Spring's cache abstraction, because eviction picks entries by sensor and time and Spring's `Cache` can only evict by exact key.

**Next step for more than one instance:** each instance has its own cache, and an instance evicts only on readings it stores itself. A late reading stored by one instance leaves the others stale until the TTL. Redis would give one shared cache, at the cost of running it.

Conventions:
- **Flyway owns the schema.** Hibernate only validates that the entities match it (`ddl-auto=validate`), so a mismatch fails at startup.
- **Never edit a migration that has been merged.** Add a new `V<n+1>__...sql` instead. Flyway checksums applied migrations and refuses to start if one changes.
- **Entities stay in `persistence`.** `core`'s domain records have no JPA annotations, and the repository implementations map between the two.
- **All timestamps are `timestamptz`**, stored and read as UTC.
- **No lazy loading outside the service layer** (`open-in-view=false`).

## Alternatives not chosen

- **DynamoDB:** no server-side aggregation, so statistics would have to be computed in application code or by a Streams and Lambda rollup pipeline.
- **MySQL:** would work, but Postgres has better time-series options.
- **H2 for tests:** its SQL dialect differs from Postgres, which hides bugs. Tests use a real Postgres instead.
- **Liquibase:** XML or YAML changelogs add ceremony that plain SQL migrations don't need.
- **Hibernate `ddl-auto=update`:** no versioned history of schema changes, and it can't express every change safely.
- **JPA for everything:** slow bulk inserts, and aggregate queries are awkward in JPQL.
- **jOOQ:** type-safe SQL that suits aggregates well, but adds code generation for a small schema.

## Useful commands and links

```sh
docker compose up -d                                              # start Postgres on its own
docker compose exec postgres psql -U copperfjord -d copperfjord   # open a SQL shell
docker compose down -v                                            # delete the database and start again
./gradlew :persistence:test                                       # migrations and repository tests on Testcontainers
```

In `psql`, `select version, description, success from flyway_schema_history;` shows which migrations have run.

- [PostgreSQL documentation](https://www.postgresql.org/docs/18/)
- [Flyway with Spring Boot](https://docs.spring.io/spring-boot/how-to/data-initialization.html#howto.data-initialization.migration-tool.flyway)
- [Spring Data JPA](https://docs.spring.io/spring-data/jpa/reference/)
- [`JdbcTemplate`](https://docs.spring.io/spring-framework/reference/data-access/jdbc/core.html)
