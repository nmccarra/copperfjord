# 6. Idempotent ingestion: the first value wins

Accepted, 2026-12-02. [#15](https://github.com/nmccarra/copperfjord/issues/15)

## Context

Sensors retry on network errors, so the same reading can arrive twice. Duplicates would distort counts and averages.

## Decision

A unique constraint on `(sensor_id, metric_type, recorded_at)`, and inserts with `ON CONFLICT DO NOTHING`. The first value stored wins, and a retry gets the same response as the first attempt. The constraint's index replaces the original index on the same columns.

## Consequences

- Retries are safe, and the database decides, so concurrent retries can't race.
- Readings are only ever inserted, never changed, so an hourly rollup (#11) could be updated one reading at a time.
- No extra index: the unique one serves queries too.
- A genuine correction, a different value for the same moment, is silently ignored. The response doesn't say which readings were new.

## Alternatives

- **`DO UPDATE`, last value wins:** allows corrections, but quietly rewrites history, and readings would no longer be insert-only.
- **An `Idempotency-Key` header:** works for any request, but needs a key store and expiry.
- **Check for duplicates in application code:** racy under concurrent requests.
