# 3. A tall table for readings

Accepted, 2026-11-29. [#2](https://github.com/nmccarra/copperfjord/issues/2)

## Context

A sensor reports several metrics at one moment: temperature, humidity and wind speed today, possibly more later. Queries pick one or more metrics.

## Decision

One row per metric value: `metric_reading(sensor_id, metric_type, value, recorded_at, received_at)`, with an index on `(sensor_id, metric_type, recorded_at)`. The domain's `MetricType` enum decides which names are valid.

## Consequences

- A new metric needs no schema change, and every metric is queried the same way, through the same index.
- No nullable columns for metrics a sensor doesn't report.
- About three times as many rows as a column per metric, each repeating the sensor and time, so more storage and index.
- The database accepts any `metric_type` string. Only the application validates it.

## Alternatives

- **A column per metric:** fewer, smaller rows, but a migration for every new metric, and nulls for sensors that don't report one.
- **JSONB values:** flexible, but aggregates need casts, and indexing by metric is harder.
