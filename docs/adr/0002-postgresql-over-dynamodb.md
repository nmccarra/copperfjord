# 2. PostgreSQL over DynamoDB

Accepted, 2026-11-29. [#2](https://github.com/nmccarra/copperfjord/issues/2)

## Context

Readings are written constantly. Queries ask for min, max, sum or average per sensor and metric over up to 31 days. The service is deployed on AWS.

## Decision

PostgreSQL 18, on RDS when deployed, and the same major version locally and in tests.

## Consequences

- Statistics are computed in the database ([ADR 4](0004-aggregate-in-sql.md)). Constraints keep data valid: foreign keys, and the unique key that makes ingestion idempotent ([ADR 6](0006-idempotent-ingestion-first-value-wins.md)).
- `timestamptz`, and a path to partitioning as data grows.
- Tests run against the real database in Testcontainers.
- A server to run and pay for, with connection limits and failover. Writes scale vertically until the table is partitioned.

## Alternatives

- **DynamoDB:** no server-side aggregation, so statistics would be computed in application code or by a Streams and Lambda rollup pipeline. Its key design also fixes the query patterns up front.
- **MySQL:** would work, but Postgres has better time-series options.
- **TimescaleDB:** the best fit for time series, but it's a database extension, not available on RDS.
