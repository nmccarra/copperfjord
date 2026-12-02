# 7. Health checks leave out the database

Accepted, 2026-12-02. [#20](https://github.com/nmccarra/copperfjord/issues/20)

## Context

The service runs as ECS tasks behind a load balancer. ECS replaces tasks that fail the load balancer's health check, and every task shares one database.

## Decision

The load balancer checks `/actuator/health/readiness`, and the ECS container check uses `/actuator/health/liveness`. Neither includes the database. Its status is only on `/actuator/health`, for monitoring. Spring Boot 4 enables the probes by default, so there's no configuration.

## Consequences

- A database outage doesn't make ECS replace every task. Replacements couldn't start anyway, since Flyway needs the database. The tasks stay up and reconnect when it's back.
- During an outage, tasks stay in rotation and return errors. Every task shares the database, so there's no healthier one to send traffic to.
- Database problems must be caught by alarms on `/actuator/health`, not by health checks. A task that alone loses its database connection isn't taken out of rotation.

## Alternatives

- **The database in readiness**, as the issue first proposed: right on Kubernetes, but on ECS a short database blip would restart every task.
- **A custom health endpoint:** reinvents what Actuator provides.
