-- Sensors that report weather readings. Location is needed by the map frontend.
CREATE TABLE sensor (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100)     NOT NULL UNIQUE,
    latitude   DOUBLE PRECISION NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude  DOUBLE PRECISION NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    created_at TIMESTAMPTZ      NOT NULL DEFAULT now()
);

-- One row per metric value (a tall table), so a new metric type needs no schema change.
-- All timestamps are timestamptz: one unambiguous instant, stored as UTC.
CREATE TABLE metric_reading (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sensor_id   BIGINT           NOT NULL REFERENCES sensor (id),
    metric_type VARCHAR(32)      NOT NULL,
    value       DOUBLE PRECISION NOT NULL,
    recorded_at TIMESTAMPTZ      NOT NULL,
    received_at TIMESTAMPTZ      NOT NULL DEFAULT now()
);

-- Serves every query: one sensor and metric over a time range. Its leading column
-- also covers lookups on the sensor_id foreign key.
CREATE INDEX idx_metric_reading_sensor_metric_recorded
    ON metric_reading (sensor_id, metric_type, recorded_at);
