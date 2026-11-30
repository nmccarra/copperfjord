# Java and Gradle

## What it is

The project is written in **Java 25**, the latest LTS release, and runs on **Amazon Corretto**, Amazon's free build of OpenJDK. It's built with **Gradle**, using build scripts written in the **Kotlin DSL** (`*.gradle.kts`).

## Why it was chosen

- **Java 25** is the current LTS release and is what Spring Boot 4 targets. Records, sealed types and pattern matching keep the domain model short.
- **Corretto** is a free OpenJDK build with long-term support, and works the same locally and in CI.
- **Gradle** has incremental builds and a build cache, so local and CI builds stay fast. Its multi-module support is what enforces the hexagonal layers (see [architecture](../architecture.md)).
- **The Kotlin DSL** type-checks build scripts and gives reliable completion in the IDE.
- **The Gradle wrapper** pins the Gradle version, so building needs only a JDK, or not even that (see the toolchain resolver below).

## How it's wired in

| File | Does |
|---|---|
| [`gradle/wrapper/gradle-wrapper.properties`](../../gradle/wrapper/gradle-wrapper.properties) | Pins the Gradle version (9.9.2). `./gradlew` downloads it on first use. |
| [`settings.gradle.kts`](../../settings.gradle.kts) | Lists the modules (`core`, `web`, `persistence`, `app`) and applies the **foojay toolchain resolver**, which downloads Corretto 25 if no matching JDK is installed. |
| [`gradle/libs.versions.toml`](../../gradle/libs.versions.toml) | The **version catalog**: one place for the versions of Spring Boot, the build plugins and Error Prone. |
| [`buildSrc/`](../../buildSrc) | **Convention plugins** shared by every module. It reads the same version catalog through `buildSrc/settings.gradle.kts`. |
| [`copperfjord.java-conventions`](../../buildSrc/src/main/kotlin/copperfjord.java-conventions.gradle.kts) | The Java 25 Corretto toolchain, Maven Central, Spotless, Error Prone, JUnit and the `-parameters` compiler flag. Every module applies it. |
| [`copperfjord.spring-library-conventions`](../../buildSrc/src/main/kotlin/copperfjord.spring-library-conventions.gradle.kts) | The Java conventions plus Spring Boot's BOM, for modules that use Spring but aren't the application (`web`, `persistence`). |
| `*/build.gradle.kts` | Each module's own dependencies. Only `app` applies the Spring Boot plugin. |

Conventions:
- **Versions go in the catalog**, not in module build files. Spring-managed libraries take their versions from Spring Boot's BOM and are declared without a version.
- **Shared build logic goes in a convention plugin**, not in `subprojects {}` or `allprojects {}` blocks.
- **The toolchain pins the vendor as well as the version**, so a different JDK on the developer's `PATH` doesn't change the build.

## Alternatives not chosen

- **Java 21 with Spring Boot 3.5:** Java 21 is still a supported LTS, but Spring Boot 3.x no longer gets open-source updates.
- **Kotlin, Node.js or Python:** Java gives static typing and mature database and testing tools, and is what most reviewers expect of a Spring service.
- **Maven:** the most widely used and fully declarative, but slower builds and verbose XML, and multi-module builds with shared conventions take more setup.
- **Gradle with the Groovy DSL:** shorter scripts, but no type checking or reliable IDE completion.
- **Temurin or another OpenJDK build:** would work as well. Corretto was picked for its free long-term support.

## Useful commands and links

```sh
./gradlew build                  # every module: format check, compile, tests
./gradlew :core:test             # one module's tests
./gradlew javaToolchains         # which JDKs Gradle found or downloaded
./gradlew wrapper --gradle-version <version>   # upgrade Gradle
./gradlew dependencies --configuration runtimeClasspath -p app
```

- [Gradle Kotlin DSL primer](https://docs.gradle.org/current/userguide/kotlin_dsl.html)
- [Version catalogs](https://docs.gradle.org/current/userguide/version_catalogs.html)
- [Convention plugins in `buildSrc`](https://docs.gradle.org/current/userguide/sharing_build_logic_between_subprojects.html)
- [Toolchains and the foojay resolver](https://docs.gradle.org/current/userguide/toolchains.html)
- [Amazon Corretto](https://aws.amazon.com/corretto/)
