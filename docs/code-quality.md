# Code quality: Spotless, Error Prone and JaCoCo

## What it is

- **Spotless** is a Gradle plugin that checks and applies formatting. Here it runs **google-java-format** on all Java source.
- **Error Prone** is a compiler plugin from Google that catches common bug patterns, such as a misused `equals`, an ignored return value or a wrong format string, while `javac` runs.
- **JaCoCo** measures which lines the tests run, and fails the build when coverage drops below a minimum.

## Why it was chosen

- **Formatting needs no thought or review.** The formatter decides, so diffs show only real changes.
- **google-java-format** has no options to argue about and is widely used.
- **Error Prone finds real bugs with few false positives**, and because it runs inside the compiler, it adds little build time and can't be skipped.
- **A modest coverage minimum (70% of lines)** catches untested code without chasing 100%. It's enforced by Gradle, so it needs no account or token for a hosted service. Raise it once the code settles.

## How it's wired in

All three are set up once in the [`copperfjord.java-conventions`](../buildSrc/src/main/kotlin/copperfjord.java-conventions.gradle.kts) convention plugin, so every module gets them. Spotless and Error Prone versions are in [`gradle/libs.versions.toml`](../gradle/libs.versions.toml).

- **Spotless** formats `src/**/*.java` with google-java-format, removes unused imports and keeps type annotations next to the type they annotate. `spotlessCheck` is part of `./gradlew build`, so unformatted code fails the build locally and in CI.
- **Error Prone** is added to the `errorprone` configuration and enabled on every `JavaCompile` task. ERROR-level checks fail the compile and WARNING-level checks are printed. Warnings in generated code are hidden.
- **JaCoCo** records coverage during each module's tests and writes HTML and XML reports after them. `jacocoTestCoverageVerification`, part of `check` and so of `build`, fails if a module's own tests cover less than 70% of its lines. Configuration classes (`**/config/**`) and the `*Application` main classes are excluded, because they're wiring that every Spring test runs. On PRs, CI posts the coverage as a comment (see [CI](ci.md)).

Conventions:
- Run `./gradlew spotlessApply` before committing, or set the IDE to google-java-format.
- Don't suppress an Error Prone check without a comment explaining why.
- Coverage is per module: a module's own tests count towards it, not tests in other modules that happen to run its code.

## Useful commands and links

```sh
./gradlew spotlessApply   # fix formatting
./gradlew spotlessCheck   # check formatting only
./gradlew compileJava     # compile with Error Prone
./gradlew test            # tests, then each module's report in <module>/build/reports/jacoco/test/html/
./gradlew jacocoTestCoverageVerification   # check the coverage minimum
```

- [Spotless Gradle plugin](https://github.com/diffplug/spotless/tree/main/plugin-gradle)
- [google-java-format](https://github.com/google/google-java-format), including IDE plugins
- [Error Prone bug patterns](https://errorprone.info/bugpatterns)
- [gradle-errorprone-plugin](https://github.com/tbroyer/gradle-errorprone-plugin)
- [Gradle JaCoCo plugin](https://docs.gradle.org/current/userguide/jacoco_plugin.html)
