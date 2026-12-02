# 5. Cache statistics in process, evicting on late readings

Accepted, 2026-12-02. [#10](https://github.com/nmccarra/copperfjord/issues/10)

## Context

The same historical queries repeat, and results for old ranges rarely change. But readings can arrive late, and a cached result must not miss one. One instance runs today.

## Decision

Cache results in process with Caffeine, in decorators in `persistence`, so `core` and the SQL don't know about it.
- Cache only ranges that ended more than the lateness window ago (1 hour).
- A late reading, one older than the window, evicts entries covering its sensor (or all sensors) and time, after its transaction commits. On-time readings can't be in a cached range, so they're ignored.
- A result computed while an eviction ran isn't kept.
- Entries expire after 1 hour regardless, as a safety net.
- Use Caffeine directly, because eviction picks entries by sensor and time.

## Consequences

- Repeated historical queries don't touch the database, and results stay correct when late readings arrive.
- The default "last 24 hours" query is never cached.
- Each instance has its own cache. With more than one, an instance only evicts for readings it stored, so the others can be stale until the TTL. Redis would give one shared cache.
- Eviction is coarse: a batch's readings for a sensor evict their whole time span, and any late reading stops results being computed at that moment from being kept.
- Accepted risk: if the server clock steps backwards, a reading in the gap can leave an entry stale until the TTL.
- The 1-hour window is a guess. `received_at - recorded_at` would measure real lateness.

## Alternatives

- **Spring's cache abstraction:** it can only evict by exact key.
- **Redis:** shared across instances, but another service to run before there's a second instance.
- **TTL only, no eviction:** results could miss late readings for up to an hour.
