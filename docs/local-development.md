# Local development

## Prerequisites

- **Java 25.** If it isn't installed, Gradle downloads Amazon Corretto 25 through the toolchain resolver.
- **Docker**, for Postgres when running the app and for Testcontainers in tests. Docker Desktop and Colima both work.

## Running

```sh
./gradlew bootRun                                             # empty database
./gradlew bootRun --args='--spring.profiles.active=fixtures'  # with demo data
```

Spring Boot's Docker Compose support starts Postgres from [`compose.yaml`](../compose.yaml) and connects to it, then Flyway applies the migrations. To run Postgres on its own: `docker compose up -d`.

### Demo data

The `fixtures` profile loads seven sensors around Galway with readings every 15 minutes for the past 60 days, about 121,000 rows in two seconds. The weather is generated from a fixed seed, so every run gives the same data. It loads only when the database has no sensors, so restarts don't duplicate it. Settings, under `fixtures.*`: `history-days` (60), `interval` (15m), `seed` (42).

To start again from empty: `docker compose down -v`.

## Building and testing

```sh
./gradlew build          # format check, Error Prone, all tests
./gradlew spotlessApply  # fix formatting
./gradlew :core:test     # one module's tests
```

- `core` tests are plain unit tests with in-memory fakes, and run in seconds.
- `persistence` and `app` tests run against a real Postgres 18 in Testcontainers.
- `web` tests drive the controllers through MockMvc, with the use cases mocked.

### Testcontainers with Colima

Testcontainers needs the Docker socket path inside the VM, which differs from the host path Colima uses. Without it, tests hang at container startup. Add to your shell profile:

```sh
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

## Code style

Formatting is google-java-format, applied by Spotless, and `./gradlew build` fails on unformatted code. Error Prone runs during compilation and fails the build on its error-level checks.
