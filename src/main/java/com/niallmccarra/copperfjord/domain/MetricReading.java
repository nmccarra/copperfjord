package com.niallmccarra.copperfjord.domain;

import java.time.Instant;
import java.util.Objects;

/** One value of one metric, reported by a sensor at a moment in time. */
public record MetricReading(SensorId sensorId, MetricType type, double value, Instant recordedAt) {

  public MetricReading {
    Objects.requireNonNull(sensorId, "sensorId");
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(recordedAt, "recordedAt");
    if (!type.isPlausible(value)) {
      throw new IllegalArgumentException(
          "%s must be between %s and %s %s, was %s"
              .formatted(type, type.min(), type.max(), type.unit(), value));
    }
  }
}
