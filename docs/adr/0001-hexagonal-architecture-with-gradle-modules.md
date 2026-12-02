# 1. Hexagonal architecture, enforced by Gradle modules

Accepted, 2026-11-29. [#55](https://github.com/nmccarra/copperfjord/issues/55)

## Context

The domain rules and use cases should be testable without Spring, HTTP or a database, and adapters should be replaceable. The first version used packages with ArchUnit rules (#36), but those rules were tests that could be weakened, and the ports-and-adapters package names were unfamiliar.

## Decision

Four Gradle modules: `core` (domain, use cases, repository interfaces, no Spring), `web` and `persistence` (each depending only on `core`), and `app` (wiring, with the adapters on its runtime classpath only). Inside them, familiar MVC names: `controller`, `service`, `repository`.

## Consequences

- A wrong-way dependency is a compile error, not a failing test.
- `core` is tested with plain unit tests. Adapters can change without touching it: the statistics cache was added as a decorator in `persistence`.
- A sensor has three shapes, the domain record, the request and response records, and the JPA entity, with mapping code between them.
- More build configuration: shared conventions in `buildSrc`, and a dependency block per module.

## Alternatives

- **One module with ArchUnit:** a simpler build, but the rules can be weakened, and they need tests.
- **Package by feature:** good cohesion, but nothing stops a feature importing JPA into its domain.
- **More modules (separate domain and application):** finer enforcement, with build overhead this project doesn't need.
