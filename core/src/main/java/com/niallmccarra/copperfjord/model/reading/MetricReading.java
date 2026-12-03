package com.niallmccarra.copperfjord.model.reading;

import com.niallmccarra.copperfjord.exceptions.InvalidReadingException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import java.time.Instant;
import java.util.Objects;

/** One value of one metric, reported by a sensor at a moment in time. */
public record MetricReading(SensorId sensorId, MetricType type, double value, Instant recordedAt) {

  public MetricReading {
    Objects.requireNonNull(sensorId, "sensorId");
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(recordedAt, "recordedAt");
    if (!type.isValid(value)) {
      throw new InvalidReadingException(
          "%s must be between %s and %s %s, was %s"
              .formatted(type, type.min(), type.max(), type.unit(), value));
    }
  }
}
