# API guide

All paths are under `/api/v1`. Requests and responses are JSON. Writes need an API key: see [authentication](#authentication).

To try any request below, use [`requests.http`](../requests.http) at the repository root. It has every endpoint and error response, ready to run from IntelliJ IDEA or VS Code (with the REST Client extension), and sends the local API key.

## OpenAPI and Swagger UI

With the app running:
- **Swagger UI**, to browse and try the endpoints: [localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).
- **The OpenAPI 3.1 spec**, as JSON: `/v3/api-docs`, or `/v3/api-docs.yaml` for YAML.

[springdoc-openapi](https://springdoc.org/) generates both from the controllers at runtime, so the paths, parameters and schemas can't drift from the code. The controllers have no OpenAPI annotations. Everything else is added in one place, `OpenApiConfiguration` (`web`):
- the title, description, licence and a relative server URL;
- tags and summaries for each endpoint, 201 for creates, and the problem-detail error responses;
- the allowed metric and statistic names, taken from the domain enums;
- the `ProblemDetail` schema, with extra fields such as `sensorId` at the top level, as they're actually sent.

A new endpoint appears in the spec automatically. Add its tag and error responses in `OpenApiConfiguration`.

Each GitHub release has the spec attached as `openapi.json`, for generating client types from a fixed version (see [CI](ci.md#releases)).

`OpenApiIntegrationTest` (`app`) checks that the spec lists every endpoint with its status codes, and that the allowed metric and statistic names match the domain's enums.

## Health checks

Outside `/api/v1`, on the same port. Spring Boot provides them through Actuator with no configuration:

| Path | Reports | Use it for |
|---|---|---|
| `/actuator/health/liveness` | The app is running | The ECS container health check |
| `/actuator/health/readiness` | Startup has finished and the app isn't shutting down | The load balancer's target group health check |
| `/actuator/health` | All of the above, plus the database | Monitoring and alarms, and CI's smoke test |

Each returns `200` with `{"status":"UP"}`, or `503` when down. Details are hidden.

Don't point the load balancer or the ECS health check at `/actuator/health`. It fails when the database is unreachable, and ECS replaces tasks whose health checks fail, so a database outage would restart every task at once. Restarting can't fix the database, and new tasks can't start until it's back. Liveness and readiness leave the database out, so the tasks stay up and reconnect when it returns.

## Authentication

Every `POST` needs an API key in the `X-API-Key` header. `GET`s, health checks and the OpenAPI docs need none. Locally, with `./gradlew bootRun` or Compose, the key is `local-dev-api-key`.

Without a key, or with a wrong one, the response is `401`:

```json
{"type": "about:blank", "title": "Unauthorized", "status": 401, "detail": "Writes need a valid API key in the X-API-Key header.", "instance": "/api/v1/sensors"}
```

In Swagger UI, use **Authorize** to set the key before trying a write. See [API keys](security.md#api-keys-on-writes) for how keys are configured and rotated.

## Sensors

Register a sensor with `POST /sensors`:

```json
{"name": "Spanish Arch", "latitude": 53.270, "longitude": -9.054}
```

Response:

```json
{"id": 8, "name": "Spanish Arch", "latitude": 53.27, "longitude": -9.054, "createdAt": "2026-11-29T20:10:00Z"}
```

Returns `201` with a `Location` header. Names must be unique (`409` otherwise). Latitude must be −90 to 90, longitude −180 to 180.

`GET /sensors` lists all sensors. `GET /sensors/{id}` returns one, or `404`.

## Readings

Submit the readings a sensor took at one moment, one value per metric, with `POST /sensors/{id}/readings`:

```json
{"recordedAt": "2026-11-29T20:00:00Z", "metrics": {"temperature": 8.4, "humidity": 91, "wind_speed": 22}}
```

Response:

```json
{"sensorId": 8, "recordedAt": "2026-11-29T20:00:00Z", "inserted": 3, "duplicates": 0}
```

Returns `201`. All readings are stored or none are. Sending the same readings again is safe, for example when a sensor retries after a network error: a metric already stored for that sensor and time isn't stored again, and is counted in `duplicates`. If every reading was already stored, the response is `200` with `inserted: 0`. A different value for a metric already stored for that sensor and time is rejected with `409`, and nothing from the request is stored. Rejected with `400` if:
- `recordedAt` has no offset, is more than 5 minutes ahead of server time, or is more than 7 days old (set with `copperfjord.ingestion.max-clock-skew` and `copperfjord.ingestion.max-reading-age`);
- a metric name is unknown, or a value is outside its range (temperature −60 to 60 °C, humidity 0 to 100 %, wind speed 0 to 400 km/h).

An unknown sensor gives `404`. Both `POST`s give `401` without a valid API key.

## Metrics query

`GET /metrics/query`

| Parameter | Required | Meaning |
|---|---|---|
| `metrics` | Yes | Comma-separated: `temperature`, `humidity`, `wind_speed` |
| `statistic` | No | `min`, `max` or `avg` (default) |
| `sensorIds` | No | Comma-separated IDs. All sensors if left out |
| `from`, `to` | No | ISO-8601 with offset. Together or not at all. 1 to 31 days. The last 24 hours if left out |

For example, `GET /metrics/query?sensorIds=1,2&metrics=temperature&statistic=max&from=2026-11-01T00:00:00Z&to=2026-11-08T00:00:00Z` returns:

```json
{
  "statistic": "max",
  "from": "2026-11-01T00:00:00Z",
  "to": "2026-11-08T00:00:00Z",
  "results": [
    {"sensorId": 1, "metric": "temperature", "unit": "°C", "value": 12.8, "readings": 672},
    {"sensorId": 2, "metric": "temperature", "unit": "°C", "value": 13.9, "readings": 672}
  ]
}
```

There's one result per sensor and metric that has readings in the range; `readings` is how many went into the value. `from` is inclusive and `to` exclusive, so consecutive ranges don't count a reading twice. An unknown sensor ID gives `404`.

## Errors

Errors are [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem details:

```json
{
  "status": 400,
  "title": "Invalid request",
  "detail": "The date range must be between 1 and 31 days, was 40 days",
  "instance": "/api/v1/metrics/query"
}
```

A `404` also includes `sensorId`. A `409` for a sensor includes `name`, and one for readings includes `conflicts`, each with `sensorId`, `metric`, `recordedAt`, `storedValue` and `sentValue`.

| Status | When |
|---|---|
| `400` | Malformed JSON, missing fields, or a domain rule broken |
| `404` | Unknown sensor |
| `409` | Duplicate sensor name, or a reading already stored with a different value |
| `500` | Unexpected error, with no internal details exposed |
