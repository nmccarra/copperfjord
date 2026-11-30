# Technology stack

One page per technology the project uses. Each page covers what it is, why it was chosen, how it's wired in, the alternatives not chosen, and useful commands and links.

The bigger decisions also have Architecture Decision Records (#30). An ADR records why a decision was made at the time. These pages describe how each tool is set up now.

| Area | Technology | Page |
|---|---|---|
| Language and build | Java 25 (Amazon Corretto), Gradle with the Kotlin DSL | [Java and Gradle](java-and-gradle.md) |
| Framework | Spring Boot 4 (Web MVC, Validation, Actuator) | [Spring Boot](spring-boot.md) |
| Code quality | Spotless with google-java-format, Error Prone | [Code quality](code-quality.md) |
| CI | GitHub Actions | [CI](ci.md) |

## Keeping this up to date

A PR that adds a technology also adds its page here and a row to this table and to the one in the [root README](../../README.md#technology-stack). The [PR template](../../.github/pull_request_template.md) asks for it.
