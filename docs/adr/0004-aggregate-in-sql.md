# 4. Compute statistics in SQL

Accepted, 2026-11-29. [#6](https://github.com/nmccarra/copperfjord/issues/6)

## Context

A query returns min, max, sum or average per sensor and metric over up to 31 days. That can be thousands of readings per sensor and metric, and far more as data grows.

## Decision

One fixed query, `metric-statistics.sql`, computes every statistic in one `GROUP BY` pass, run through JDBC. The repository picks the requested statistic from the row. No SQL is built at runtime.

## Consequences

- One row per sensor and metric leaves the database, never the raw readings.
- No query building, so no injection risk, and one query to review and index for.
- The logic lives in SQL, so it's only tested against a real Postgres.
- All four statistics are computed even when one is asked for. They come from the same pass, so it costs little.
- Very large ranges still scan raw rows. An hourly rollup table (#11) is the next step if data volume makes that slow.

## Alternatives

- **Load readings and aggregate in Java:** memory and transfer grow with the range.
- **JPQL or the Criteria API:** awkward for aggregates, and less clear than SQL.
- **A rollup table now:** faster for long ranges, but not needed at current volumes, and it needs its own handling of late readings.
