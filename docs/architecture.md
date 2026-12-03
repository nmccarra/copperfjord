# Architecture

The project uses hexagonal architecture (ports and adapters): the domain sits in the middle and knows nothing about HTTP or databases. Each layer is a Gradle module, so the compiler enforces the dependency rules.

## Modules

```
            ┌──────────────── app ────────────────┐
            │  Spring Boot main, wiring, fixtures │
            └──┬──────────────┬────────────────┬──┘
     runtimeOnly│              │implementation   │runtimeOnly
               ▼              ▼                 ▼
            ┌─────┐       ┌──────┐       ┌─────────────┐
            │ web │──────▶│ core │◀──────│ persistence │
            └─────┘       └──────┘       └─────────────┘
         controllers    model,             JPA and JDBC
         and DTOs       exceptions,        repositories,
                        service,           Flyway migrations
                        repository
                        interfaces
```

| Module | Contains | Depends on |
|---|---|---|
| `core` | `model` (records, in `sensor`, `reading`, `metric` and `statistic` sub-packages), `exceptions` (domain exceptions), `service` (use cases), `repository` (interfaces, the ports) | Nothing, no Spring |
| `web` | `controller`: REST controllers. `dto`: request and response records, in `sensor`, `reading` and `statistic` sub-packages. `error`: the handler that turns exceptions into problem details. `security`: the API key on writes. `config`: the OpenAPI spec | `core` |
| `persistence` | Repository implementations by area (`sensor`, `reading`, `statistic`), the JPA `entity` package, and the SQL | `core` |
| `app` | The Spring Boot application, bean wiring and the demo fixtures | `core`; `web` and `persistence` at runtime only |

The rules this gives you:
- **`core` can't use Spring, JPA or HTTP types.** They aren't on its classpath.
- **`web` and `persistence` can't see each other.** A controller can't reach a repository implementation, only a use case.
- **`app` can't call adapter classes directly.** They're on its runtime classpath only, found by component scanning.

Planting a wrong-way import fails the build, so there's no need for ArchUnit or similar tests.

## A request, end to end

`POST /api/v1/sensors/{id}/readings`:

1. `ReadingController` (`web`) checks the JSON shape and maps it to domain types.
2. `ReadingIngestionService` (`core`) checks the sensor exists, the values are in range and the time is within the configured limits: not too far ahead of server time, and not too old.
3. `ReadingRepository` (a `core` interface) is implemented by `EvictingReadingRepository` (`persistence`). It calls `JdbcReadingRepository`, which batch-inserts the readings in one transaction, skips any already stored with the same value, and rolls back if one is stored with a different value. After the commit, it evicts the cached statistics the readings change.
4. Domain exceptions become problem-detail responses in `ProblemDetailExceptionHandler`: validation errors 400, unknown sensor 404, duplicate sensor name or conflicting reading 409.

## Persistence choices

- **Sensors use Spring Data JPA:** simple entity CRUD.
- **Readings and statistics use JDBC:** batch inserts and a single aggregate query ([`metric-statistics.sql`](../persistence/src/main/resources/sql/metric-statistics.sql)) that computes min, max and average in one pass.
- **Flyway owns the schema.** Hibernate only validates that the entities match it.

## Wiring

Use cases in `core` are plain classes. `app/config/UseCaseConfiguration` creates them as beans and injects a `Clock`, so time-based rules can be tested with a fixed clock. It also gives `ReadingIngestionService` its `Limits` (a record nested in the service), built from `IngestionProperties` (`copperfjord.ingestion.*`), so `core` never reads Spring configuration.
