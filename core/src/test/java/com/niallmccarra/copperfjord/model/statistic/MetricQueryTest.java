package com.niallmccarra.copperfjord.model.statistic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.exceptions.InvalidQueryException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MetricQueryTest {

  private static final DateRange DAY =
      DateRange.lastDayBefore(Instant.parse("2026-11-28T12:00:00Z"));

  @Test
  void coversAllSensorsWhenNoneAreGiven() {
    var query = new MetricQuery(Set.of(), Set.of(MetricType.TEMPERATURE), Statistic.AVG, DAY);

    assertThat(query.allSensors()).isTrue();
  }

  @Test
  void coversOnlyTheGivenSensors() {
    var query =
        new MetricQuery(
            Set.of(new SensorId(1)), Set.of(MetricType.TEMPERATURE), Statistic.AVG, DAY);

    assertThat(query.allSensors()).isFalse();
  }

  @Test
  void requiresAtLeastOneMetric() {
    assertThatExceptionOfType(InvalidQueryException.class)
        .isThrownBy(() -> new MetricQuery(Set.of(), Set.of(), Statistic.AVG, DAY))
        .withMessage("At least one metric is required");
  }
}
