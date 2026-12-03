package com.niallmccarra.copperfjord.model.reading;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import java.time.Instant;
import java.util.Objects;

/**
 * A reading sent with a different value from the one already stored for its sensor, metric and
 * time.
 */
public record ReadingConflict(
    SensorId sensorId,
    MetricType metric,
    Instant recordedAt,
    double storedValue,
    double sentValue) {

  public ReadingConflict {
    Objects.requireNonNull(sensorId, "sensorId");
    Objects.requireNonNull(metric, "metric");
    Objects.requireNonNull(recordedAt, "recordedAt");
  }
}
