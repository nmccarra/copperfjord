<p align="center"><img src="docs/images/weather.svg" width="96" alt=""></p>

<h1 align="center">copperfjord</h1>

A REST API that takes in weather readings from sensors and answers aggregate queries: min, max, sum or average of temperature, humidity and wind speed, for chosen sensors over a date range.

## Quick start

You need Java 25 and Docker. Gradle downloads the JDK if it's missing.

```sh
./gradlew bootRun --args='--spring.profiles.active=fixtures'
```

This starts Postgres through Docker Compose, applies the schema, and loads seven demo sensors around Galway with 60 days of readings. Leave out the profile to start with an empty database.

```sh
curl -s localhost:8080/api/v1/sensors
curl -s 'localhost:8080/api/v1/metrics/query?metrics=temperature,humidity&statistic=avg'
```

Writes need an API key in the `X-API-Key` header. Locally it's `local-dev-api-key`:

```sh
curl -s -X POST localhost:8080/api/v1/sensors -H 'X-API-Key: local-dev-api-key' \
  -H 'Content-Type: application/json' -d '{"name": "Spanish Arch", "latitude": 53.270, "longitude": -9.054}'
```

With only Docker installed, build and run the API and Postgres in containers instead:

```sh
SPRING_PROFILES_ACTIVE=fixtures docker compose --profile app up --build
```

`./gradlew build` runs the formatter, static analysis and all tests. See [local development](docs/local-development.md) for more, including a Testcontainers setting needed with Colima.

## API

| Method | Path | Does |
|---|---|---|
| `POST` | `/api/v1/sensors` | Register a sensor |
| `GET` | `/api/v1/sensors`, `/api/v1/sensors/{id}` | List sensors, or get one |
| `POST` | `/api/v1/sensors/{id}/readings` | Submit readings for one moment |
| `GET` | `/api/v1/metrics/query` | Query a statistic per sensor and metric |

The `POST` endpoints need an API key in the `X-API-Key` header; reads don't. Errors use RFC 9457 problem details. Request and response examples are in the [API guide](docs/api.md). With the app running, Swagger UI is at [localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) and the OpenAPI spec at `/v3/api-docs`.

## Design

The main decisions, and why they were made, are recorded as [Architecture Decision Records](docs/adr/README.md):

1. [Hexagonal architecture, enforced by Gradle modules](docs/adr/0001-hexagonal-architecture-with-gradle-modules.md)
2. [PostgreSQL over DynamoDB](docs/adr/0002-postgresql-over-dynamodb.md)
3. [A tall table for readings](docs/adr/0003-tall-table-for-readings.md)
4. [Compute statistics in SQL](docs/adr/0004-aggregate-in-sql.md)
5. [Cache statistics in process, evicting on late readings](docs/adr/0005-cache-statistics-in-process.md)
6. [Idempotent ingestion: the first value wins](docs/adr/0006-idempotent-ingestion-first-value-wins.md)
7. [Health checks leave out the database](docs/adr/0007-health-checks-exclude-the-database.md)
8. [A static API key on writes](docs/adr/0008-api-key-on-writes.md)

Also:
- **Validation in the domain.** Records check their own rules, so each rule lives in one place and the web layer checks only the request shape.

## Technology stack

| Area | Technology |
|---|---|
| Language and build | Java 25 (Corretto), Gradle with the Kotlin DSL |
| Framework | Spring Boot 4: Web MVC, Validation, Actuator |
| API docs | [springdoc-openapi, Swagger UI](docs/api.md#openapi-and-swagger-ui) |
| Code quality | [Spotless with google-java-format, Error Prone, JaCoCo](docs/code-quality.md) |
| CI | [GitHub Actions](docs/ci.md) |
| Containers | [Docker: a multi-stage Dockerfile, Compose](docs/local-development.md#running-in-docker) |
| Security | [Spring Security (API keys), CodeQL, Dependabot, secret scanning with push protection](docs/security.md) |
| Persistence | [PostgreSQL 18, Flyway, Spring Data JPA, JDBC, Caffeine](docs/persistence.md) |
| Local development and testing | [Docker Compose, Testcontainers, JUnit 5, AssertJ](docs/local-development.md) |

The linked pages cover why the tool was chosen and how it's wired in.

## Assumptions

Where the brief was open:

- **"Latest data"** means the 24 hours before the request when no range is given.
- **Range:** `from` is inclusive and `to` exclusive. It must cover 1 to 31 days, and both must be given together.
- **Results are per sensor and metric.** Leaving out `sensorIds` means all sensors. Combinations with no readings in the range are omitted.
- **The statistic defaults to `avg`.**
- **Metrics** are temperature (°C, −60 to 60), humidity (%, 0 to 100) and wind speed (km/h, 0 to 400). Values outside these ranges are rejected as sensor faults.
- **Timestamps** must include an offset and are stored in UTC. Readings more than a minute in the future are rejected.

## Not done yet

No authentication or pagination, and no deployment. These are tracked as issues on the [project board](https://github.com/users/nmccarra/projects/6).
