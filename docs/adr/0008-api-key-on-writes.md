# 8. A static API key on writes

Accepted, 2026-12-02. [#18](https://github.com/nmccarra/copperfjord/issues/18)

## Context

The demo is public. Reads are meant to be open, and a planned SPA only reads. Writes come from trusted machines, such as sensors and ingestion jobs.

## Decision

Spring Security requires a key in the `X-API-Key` header on every `/api/v1` request except `GET`, so new write endpoints are protected by default.
- Keys are a list from `COPPERFJORD_SECURITY_API_KEYS` (Secrets Manager on ECS), so a key can be rotated without downtime.
- The app won't start without a key of at least 16 characters.
- Keys are compared in constant time, and a rejection is a `401` problem detail.
- The API is exempt from CSRF protection, since it authenticates with a header, not cookies. CSRF stays on for anything else.

## Consequences

- Simple for machine clients, with no AWS SDK in the app. A missing setting fails closed.
- All writers share one identity: they can't be told apart, and one can't be revoked without rotating the key for all.
- The key is a bearer secret. It needs HTTPS, and it can never be put in a browser app. If the SPA ever writes, it needs user sign-in.

## Alternatives

- **OAuth2 or JWT:** right for user-facing auth, but too much for one kind of trusted writer.
- **Mutual TLS:** strong, but heavy to set up, run and test.
- **Spring Security's defaults:** a login form and generated password, not suited to an API.
