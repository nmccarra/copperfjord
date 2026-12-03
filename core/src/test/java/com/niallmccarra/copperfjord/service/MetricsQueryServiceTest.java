package com.niallmccarra.copperfjord.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.exceptions.InvalidDateRangeException;
import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.model.statistic.DateRange;
import com.niallmccarra.copperfjord.model.statistic.MetricQuery;
import com.niallmccarra.copperfjord.model.statistic.MetricStatistic;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import com.niallmccarra.copperfjord.repository.MetricStatisticsRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MetricsQueryServiceTest {

  private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

  private final InMemorySensorRepository sensors = new InMemorySensorRepository();
  private final RecordingStatistics statistics = new RecordingStatistics();
  private final MetricsQueryService metricsQueryService =
      new MetricsQueryService(sensors, statistics, Clock.fixed(NOW, ZoneOffset.UTC));

  private SensorId eyreSquare;

  @BeforeEach
  void registerSensor() {
    eyreSquare = sensors.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049))).id();
  }

  @Test
  void passesTheQueryToTheRepositoryAndReturnsItsResults() {
    var from = NOW.minus(Duration.ofDays(7));
    var expected = new MetricStatistic(eyreSquare, MetricType.TEMPERATURE, 9.4, 672);
    statistics.results = List.of(expected);

    var result =
        metricsQueryService.query(
            Set.of(eyreSquare), Set.of(MetricType.TEMPERATURE), Statistic.AVG, from, NOW);

    assertThat(result.results()).containsExactly(expected);
    assertThat(result.statistic()).isEqualTo(Statistic.AVG);
    assertThat(result.range()).isEqualTo(new DateRange(from, NOW));
    assertThat(statistics.queries)
        .containsExactly(
            new MetricQuery(
                Set.of(eyreSquare),
                Set.of(MetricType.TEMPERATURE),
                Statistic.AVG,
                new DateRange(from, NOW)));
  }

  @Test
  void defaultsToTheLatestDayWhenNoRangeIsGiven() {
    var result =
        metricsQueryService.query(Set.of(), Set.of(MetricType.HUMIDITY), Statistic.MAX, null, null);

    assertThat(result.range()).isEqualTo(new DateRange(NOW.minus(Duration.ofDays(1)), NOW));
  }

  @Test
  void coversAllSensorsWhenNoneAreGiven() {
    metricsQueryService.query(Set.of(), Set.of(MetricType.HUMIDITY), Statistic.MAX, null, null);

    assertThat(statistics.queries.getFirst().allSensors()).isTrue();
  }

  @Test
  void rejectsAnUnknownSensorWithoutQuerying() {
    var unknown = new SensorId(999);

    assertThatExceptionOfType(SensorNotFoundException.class)
        .isThrownBy(() ->
            metricsQueryService.query(
                Set.of(eyreSquare, unknown),
                Set.of(MetricType.TEMPERATURE),
                Statistic.AVG,
                null,
                null))
        .satisfies(e -> assertThat(e.sensorId()).isEqualTo(unknown));
    assertThat(statistics.queries).isEmpty();
  }

  @Test
  void rejectsAnInvalidRangeWithoutQuerying() {
    assertThatExceptionOfType(InvalidDateRangeException.class)
        .isThrownBy(() ->
            metricsQueryService.query(
                Set.of(), Set.of(MetricType.TEMPERATURE), Statistic.AVG, NOW, null));
    assertThat(statistics.queries).isEmpty();
  }

  /** Records each query and returns canned results. */
  private static final class RecordingStatistics implements MetricStatisticsRepository {
    final List<MetricQuery> queries = new ArrayList<>();
    List<MetricStatistic> results = List.of();

    @Override
    public List<MetricStatistic> compute(MetricQuery query) {
      queries.add(query);
      return results;
    }
  }
}
