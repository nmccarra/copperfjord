# Local development

## Prerequisites

- **A JDK, 17 or newer**, to run Gradle. The code builds with Java 25: if it isn't installed, Gradle downloads Amazon Corretto 25 through the toolchain resolver. Without any Java, use [Docker](#running-in-docker) instead.
- **Docker**, for Postgres when running the app and for Testcontainers in tests. Docker Desktop and Colima both work.

## Running

```sh
./gradlew bootRun                                             # empty database
./gradlew bootRun --args='--spring.profiles.active=fixtures'  # with demo data
./gradlew bootTestRun                                         # against a Testcontainers Postgres instead of Compose
```

Spring Boot's Docker Compose support starts Postgres from [`compose.yaml`](../compose.yaml) and connects to it, then Flyway applies the migrations. There are no connection settings to configure. To run Postgres on its own: `docker compose up -d`.

How it's wired in:
- **[`compose.yaml`](../compose.yaml)** runs Postgres 18 (Alpine) on port 5432, with a health check so the app waits until it's ready.
- **[`app/build.gradle.kts`](../app/build.gradle.kts)** adds `spring-boot-docker-compose` as `developmentOnly`, so `bootRun` uses it but the built jar and the tests don't. `bootRun` runs from the repository root, where `compose.yaml` lives.
- **[`TestCopperfjordApplication`](../app/src/test/java/com/niallmccarra/copperfjord/TestCopperfjordApplication.java)** is the entry point for `bootTestRun`.

### Running in Docker

With only Docker installed, no Java needed:

```sh
docker compose --profile app up --build                                   # empty database
SPRING_PROFILES_ACTIVE=fixtures docker compose --profile app up --build   # with demo data
```

This builds the API image from the [`Dockerfile`](../Dockerfile) and runs it next to Postgres, in separate containers. It also builds the [map frontend](https://github.com/nmccarra/copperfjord-spa) straight from its repository and serves it at [localhost:3000](http://localhost:3000), with nginx proxying `/api` to the API. The `app` and `spa` services are behind a Compose profile, so `./gradlew bootRun` and a plain `docker compose up` still start only Postgres. Run one or the other: both use port 8080.

To build a local checkout of the frontend instead of its `main` branch, point Compose at it: `COPPERFJORD_SPA_CONTEXT=../copperfjord-spa`.

The Dockerfile has two stages:
- **Build:** Corretto 25 builds the jar with the Gradle wrapper. The Gradle download, `buildSrc` and dependencies are cached in their own layer, so a code change only recompiles. Tests aren't run here; CI runs them.
- **Runtime:** headless Corretto 25 with the jar split into layers (dependencies, Spring Boot loader, application), so a code change only replaces the small application layer. It runs as an unprivileged user, and the heap is sized from the container's memory limit.

The image stays on your machine. CI builds it, with the frontend, and checks it starts healthy on every PR, but doesn't push it anywhere (see [CI](ci.md)).

If `docker compose` isn't found, you probably have the standalone `docker-compose` (for example from Homebrew): use that command instead.

### Demo data

The `fixtures` profile loads seven sensors around Galway with readings every 15 minutes for the past 60 days, about 121,000 rows in two seconds. The weather is generated from a fixed seed, so every run gives the same data. It loads only when the database has no sensors, so restarts don't duplicate it. Settings, under `fixtures.*`: `history-days` (60), `interval` (15m), `seed` (42).

To start again from empty: `docker compose down -v`.

### Calling the API locally: use `local-dev-api-key`

Reads need no key. **Writes need an API key, and locally it's `local-dev-api-key`**, sent in the `X-API-Key` header. `bootRun`, `bootTestRun` and the Compose `app` service all set it, so there's nothing to configure. [`requests.http`](../requests.http) sends it with every write, and has an example of every endpoint and error response to run from IntelliJ IDEA or VS Code (with the REST Client extension).

Without the header, a write gets `401`. In [Swagger UI](http://localhost:8080/swagger-ui.html), click **Authorize** and enter `local-dev-api-key` before trying a write.

To use a different key, set `COPPERFJORD_SECURITY_API_KEYS` before starting (at least 16 characters; a comma-separated list sets several): `COPPERFJORD_SECURITY_API_KEYS=my-own-local-key-123 ./gradlew bootRun`. The key is for local use only (see [API keys](security.md#api-keys-on-writes)).

## Building and testing

```sh
./gradlew build                                  # format check, Error Prone, all tests, coverage minimum
./gradlew spotlessApply                          # fix formatting
./gradlew :core:test                             # one module's tests
./gradlew :core:test --tests '*ReadingIngestionService*'  # matching tests in one module
```

Test reports are in `<module>/build/reports/tests/test/index.html`, and coverage reports in `<module>/build/reports/jacoco/test/html/index.html`. Each module's tests must cover at least 70% of its lines (see [code quality](code-quality.md)).

Tests use **JUnit 6** (Jupiter) and **AssertJ**, added to every module by the [`copperfjord.java-conventions`](../buildSrc/src/main/kotlin/copperfjord.java-conventions.gradle.kts) plugin with versions from Spring Boot's BOM. Each layer is tested at the cheapest level that proves it:

| Module | Tests | Uses |
|---|---|---|
| `core` | Domain records and use cases | Plain unit tests, in-memory fake repositories, a fixed `Clock` |
| `web` | Controllers: HTTP in and out | Standalone MockMvc, use cases mocked with Mockito |
| `persistence` | Migrations, the repositories and the SQL | `@SpringBootTest` with Testcontainers Postgres |
| `app` | End to end, from HTTP to the database | `@SpringBootTest` with Testcontainers, each test rolled back with `@Transactional`, except those checking a rollback, which run outside a transaction and clean up after themselves |

`core` and `web` tests don't start Docker or Spring, so they run in seconds. Tests that need the database go in `persistence` or `app`.

### Testcontainers

**Testcontainers** starts a throwaway Postgres in Docker for the tests. Tests run against the real database, the same Postgres 18 image as `compose.yaml`, because an in-memory database would hide differences in SQL dialect.

[`TestcontainersConfiguration`](../persistence/src/testFixtures/java/com/niallmccarra/copperfjord/persistence/TestcontainersConfiguration.java) defines the container, with `@ServiceConnection` so Spring Boot connects to it without properties. It waits for both the database's ready message and the mapped port, because Colima and Rancher Desktop forward ports a moment late. It's in `persistence`'s test fixtures, so `app`'s tests use the same container. Change its image together with `compose.yaml`.

### Testcontainers with Colima

Testcontainers needs the Docker socket path inside the VM, which differs from the host path Colima uses. Without it, tests hang at container startup. Add to your shell profile:

```sh
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

## Code style

Formatting is google-java-format, applied by Spotless, and `./gradlew build` fails on unformatted code. Error Prone runs during compilation and fails the build on its error-level checks. See [code quality](code-quality.md).

## Links

- [Spring Boot Docker Compose support](https://docs.spring.io/spring-boot/reference/features/dev-services.html#features.dev-services.docker-compose)
- [Spring Boot Testcontainers support](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html)
- [Testcontainers for Java](https://java.testcontainers.org/)
- [JUnit user guide](https://docs.junit.org/current/user-guide/)
- [AssertJ](https://assertj.github.io/doc/)
