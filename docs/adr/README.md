# Architecture Decision Records

Each record says why a decision was made, at the time it was made, and what it cost. How things work now is in the rest of [`docs/`](..).

| # | Decision | Date |
|---|---|---|
| [1](0001-hexagonal-architecture-with-gradle-modules.md) | Hexagonal architecture, enforced by Gradle modules | 2026-11-29 |
| [2](0002-postgresql-over-dynamodb.md) | PostgreSQL over DynamoDB | 2026-11-29 |
| [3](0003-tall-table-for-readings.md) | A tall table for readings | 2026-11-29 |
| [4](0004-aggregate-in-sql.md) | Compute statistics in SQL | 2026-11-29 |
| [5](0005-cache-statistics-in-process.md) | Cache statistics in process, evicting on late readings | 2026-12-02 |
| [6](0006-idempotent-ingestion-first-value-wins.md) | Idempotent ingestion: the first value wins | 2026-12-02 |
| [7](0007-health-checks-exclude-the-database.md) | Health checks leave out the database | 2026-12-02 |
| [8](0008-api-key-on-writes.md) | A static API key on writes | 2026-12-02 |

A new record copies the sections of an existing one: Context, Decision, Consequences, Alternatives. Don't rewrite an accepted record: add a new one that supersedes it, and mark the old one as superseded.
