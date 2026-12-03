package com.niallmccarra.copperfjord.model.statistic;

import com.niallmccarra.copperfjord.exceptions.InvalidQueryException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import java.util.Objects;
import java.util.Set;

/**
 * What a metrics query asks for. An empty {@code sensorIds} means every sensor; at least one metric
 * is required.
 */
public record MetricQuery(
    Set<SensorId> sensorIds, Set<MetricType> metrics, Statistic statistic, DateRange range) {

  public MetricQuery {
    sensorIds = Set.copyOf(Objects.requireNonNull(sensorIds, "sensorIds"));
    metrics = Set.copyOf(Objects.requireNonNull(metrics, "metrics"));
    Objects.requireNonNull(statistic, "statistic");
    Objects.requireNonNull(range, "range");
    if (metrics.isEmpty()) {
      throw new InvalidQueryException("At least one metric is required");
    }
  }

  /** Whether the query covers every sensor. */
  public boolean allSensors() {
    return sensorIds.isEmpty();
  }
}
