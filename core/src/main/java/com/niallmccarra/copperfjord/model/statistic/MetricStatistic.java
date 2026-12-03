package com.niallmccarra.copperfjord.model.statistic;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import java.util.Objects;

/** The computed statistic for one sensor and metric, and how many readings it was computed from. */
public record MetricStatistic(SensorId sensorId, MetricType metric, double value, long readings) {

  public MetricStatistic {
    Objects.requireNonNull(sensorId, "sensorId");
    Objects.requireNonNull(metric, "metric");
  }
}
