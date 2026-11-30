# Spring Boot

## What it is

**Spring Boot 4** is a framework for building Spring applications with auto-configuration and opinionated defaults. The project uses three of its starters:

- **Web MVC:** REST controllers on an embedded Tomcat.
- **Validation:** Jakarta Bean Validation (Hibernate Validator) for request bodies and parameters.
- **Actuator:** operational endpoints such as health.

Persistence starters are covered in their own pages.

## Why it was chosen

- REST, validation, persistence and testing need little setup, and most Java reviewers know it.
- **Spring Boot 4** is the supported line. Open-source support for 3.x ended in June 2026.
- Its **BOM** manages compatible versions of Spring, Jackson, Hibernate, JUnit, Testcontainers and more, so the build declares very few versions.
- **Web MVC** rather than WebFlux: the work is short database queries over blocking JDBC, which a normal thread pool handles well, and blocking code is simpler to read and test.

## How it's wired in

| Where | What |
|---|---|
| [`gradle/libs.versions.toml`](../../gradle/libs.versions.toml) | The Spring Boot version (4.2.0) and its BOM. |
| [`app/build.gradle.kts`](../../app/build.gradle.kts) | The only module with the Spring Boot plugin, which builds the runnable jar and adds `bootRun`. Depends on the Actuator starter. |
| [`web/build.gradle.kts`](../../web/build.gradle.kts) | The Web MVC and Validation starters, with their test starters. |
| `CopperfjordApplication` (`app`) | The `@SpringBootApplication` main class. Component scanning finds the controllers in `web` and the repositories in `persistence`. |
| [`UseCaseConfiguration`](../../app/src/main/java/com/niallmccarra/copperfjord/config/UseCaseConfiguration.java) | Creates the use cases in `core` as beans. `core` has no Spring, so they're plain classes with no annotations. Also provides the `Clock`. |
| [`ProblemDetailExceptionHandler`](../../web/src/main/java/com/niallmccarra/copperfjord/controller/ProblemDetailExceptionHandler.java) | Turns domain and validation exceptions into RFC 9457 problem details. |
| [`app/src/main/resources/application.properties`](../../app/src/main/resources/application.properties) | Application settings. |

Conventions:
- **Only `web` and `persistence` use Spring annotations**, and `app` wires `core` in with `@Bean` methods. See [architecture](../architecture.md).
- **Bean Validation checks only the request shape** (required fields, types). Domain rules are checked in `core`'s records.
- **All endpoints are under `/api/v1`**, so the API can change later without breaking clients.
- **Actuator** exposes only `/actuator/health` for now, the default. Readiness probes and Prometheus metrics come with #20 and #21.

## Alternatives not chosen

- **Quarkus or Micronaut:** faster startup and smaller images, but a smaller ecosystem and less familiar to most readers.
- **Spring WebFlux:** non-blocking, but reactive code is harder to read and debug, and JDBC is blocking anyway.
- **No framework (Javalin, plain JDK HTTP server):** fewer dependencies, but validation, error handling, persistence and test support would all be written by hand.

## Useful commands and links

```sh
./gradlew bootRun                                             # run with an empty database
./gradlew bootRun --args='--spring.profiles.active=fixtures'  # run with demo data
./gradlew :app:bootJar                                        # build the runnable jar
curl -s localhost:8080/actuator/health
```

- [Spring Boot reference](https://docs.spring.io/spring-boot/reference/)
- [Spring Web MVC](https://docs.spring.io/spring-framework/reference/web/webmvc.html)
- [Validation](https://docs.spring.io/spring-boot/reference/io/validation.html)
- [Actuator endpoints](https://docs.spring.io/spring-boot/reference/actuator/endpoints.html)
- [Problem details (RFC 9457)](https://www.rfc-editor.org/rfc/rfc9457)
