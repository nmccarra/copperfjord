package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.exceptions.InvalidDateRangeException;
import com.niallmccarra.copperfjord.exceptions.InvalidQueryException;
import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.model.statistic.DateRange;
import com.niallmccarra.copperfjord.model.statistic.MetricQuery;
import com.niallmccarra.copperfjord.model.statistic.MetricQueryResult;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import com.niallmccarra.copperfjord.repository.MetricStatisticsRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;

/**
 * Answers "give me the {statistic} of {metrics} for {sensors} over {range}". The database computes
 * the statistic; this class applies the query rules.
 */
public class MetricsQueryService {

  private final SensorRepository sensors;
  private final MetricStatisticsRepository statistics;
  private final Clock clock;

  public MetricsQueryService(
      SensorRepository sensors, MetricStatisticsRepository statistics, Clock clock) {
    this.sensors = sensors;
    this.statistics = statistics;
    this.clock = clock;
  }

  /**
   * Runs the query. With no {@code from} and {@code to}, it covers the latest day.
   *
   * @param sensorIds the sensors to include; empty means every sensor
   * @throws SensorNotFoundException if a requested sensor isn't registered
   * @throws InvalidQueryException if no metrics are requested
   * @throws InvalidDateRangeException if only one bound is given or the range breaks a rule
   */
  public MetricQueryResult query(
      Set<SensorId> sensorIds,
      Set<MetricType> metrics,
      Statistic statistic,
      Instant from,
      Instant to) {
    var range = DateRange.ofOptional(from, to, clock.instant());
    var query = new MetricQuery(sensorIds, metrics, statistic, range);
    query.sensorIds().stream()
        .filter(id -> !sensors.existsById(id))
        .findFirst()
        .ifPresent(missing -> {
          throw new SensorNotFoundException(missing);
        });
    return new MetricQueryResult(statistic, range, statistics.compute(query));
  }
}
