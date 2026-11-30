# Local development and testing: Docker Compose, Testcontainers, JUnit and AssertJ

## What it is

- **Docker Compose** runs Postgres locally from [`compose.yaml`](../compose.yaml). **Spring Boot's Docker Compose support** starts it on `./gradlew bootRun` and connects to it.
- **Testcontainers** starts a throwaway Postgres in Docker for each test run.
- **JUnit 5** runs the tests, and **AssertJ** gives fluent assertions. Web tests also use **MockMvc** and **Mockito**.

## Why it was chosen

- **One command to run the app.** `./gradlew bootRun` starts the database, connects to it and applies the schema, with no connection settings to configure.
- **Tests run against the real database.** The same Postgres 18 image locally, in tests and in CI means SQL that passes the tests works in production. An in-memory database would hide dialect differences.
- **JUnit 5 and AssertJ** are the standard pair for Spring projects, and Spring Boot's BOM manages their versions.
- **Each layer is tested at the cheapest level that proves it:** `core` with plain unit tests and in-memory fakes, `web` with MockMvc and mocked use cases, and `persistence` and `app` against Postgres.

## How it's wired in

| Where | What |
|---|---|
| [`compose.yaml`](../compose.yaml) | Postgres 18 (Alpine) on port 5432, with a health check so the app waits until it's ready. |
| [`app/build.gradle.kts`](../app/build.gradle.kts) | `spring-boot-docker-compose` as `developmentOnly`, so it's used by `bootRun` but left out of the built jar and the tests. `bootRun` runs from the repository root, where `compose.yaml` lives. |
| [`TestcontainersConfiguration`](../persistence/src/testFixtures/java/com/niallmccarra/copperfjord/persistence/TestcontainersConfiguration.java) | The Postgres container, with `@ServiceConnection` so Spring Boot connects to it without properties. It waits for the database log message and the mapped port, because Colima and Rancher Desktop forward ports a moment late. It's in `persistence`'s test fixtures, so `app`'s tests use the same container. |
| [`TestCopperfjordApplication`](../app/src/test/java/com/niallmccarra/copperfjord/TestCopperfjordApplication.java) | Runs the app against a Testcontainers Postgres instead of Compose: `./gradlew bootTestRun`. |
| [`copperfjord.java-conventions`](../buildSrc/src/main/kotlin/copperfjord.java-conventions.gradle.kts) | Adds JUnit 5, AssertJ and the JUnit Platform launcher to every module, with versions from Spring Boot's BOM, and runs tests on the JUnit Platform. |

| Module | Tests | Uses |
|---|---|---|
| `core` | Domain records and use cases | JUnit and AssertJ, in-memory fake repositories, a fixed `Clock` |
| `web` | Controllers: HTTP in and out | Standalone MockMvc, use cases mocked with Mockito |
| `persistence` | Migrations, the repositories and the SQL | `@SpringBootTest` with Testcontainers Postgres |
| `app` | End to end, from HTTP to the database | `@SpringBootTest` with Testcontainers, each test rolled back with `@Transactional` |

Conventions:
- **Use the same Postgres image** in `compose.yaml` and `TestcontainersConfiguration`, and change both together.
- **Tests that need the database go in `persistence` or `app`.** `core` and `web` tests don't start Docker or Spring, so they run in seconds.
- **On Colima, set `TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE`.** Without it, tests hang at container startup. See [local development](local-development.md#testcontainers-with-colima).

## Alternatives not chosen

- **Postgres installed on the machine:** a different version per developer, and setup steps to document.
- **Starting Compose by hand with connection settings in `application.properties`:** works, but it's an extra step and the settings would be duplicated.
- **H2 or another embedded database for tests:** fast, but its SQL dialect differs from Postgres, which hides bugs.
- **Embedded Postgres libraries (Zonky):** no Docker needed, but they lag behind Postgres releases, and Docker is needed anyway for Compose.
- **Hamcrest assertions:** work, but AssertJ's fluent API reads better and has richer messages. Hamcrest matchers are still used in MockMvc's `jsonPath`, where they're the expected style.

## Useful commands and links

```sh
./gradlew bootRun                                             # starts Postgres through Compose
./gradlew bootRun --args='--spring.profiles.active=fixtures'  # with demo data
./gradlew bootTestRun                                         # against a Testcontainers Postgres instead
./gradlew test                                                # every module's tests
./gradlew :core:test --tests '*IngestReadings*'               # matching tests in one module
docker compose ps                                             # is Postgres running?
```

Test reports are in `<module>/build/reports/tests/test/index.html`.

- [Spring Boot Docker Compose support](https://docs.spring.io/spring-boot/reference/features/dev-services.html#features.dev-services.docker-compose)
- [Spring Boot Testcontainers support](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html)
- [Testcontainers for Java](https://java.testcontainers.org/)
- [JUnit 5 user guide](https://junit.org/junit5/docs/current/user-guide/)
- [AssertJ](https://assertj.github.io/doc/)
