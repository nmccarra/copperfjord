package com.niallmccarra.copperfjord.persistence.statistic;

import static org.assertj.core.api.Assertions.assertThat;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.model.statistic.DateRange;
import com.niallmccarra.copperfjord.model.statistic.MetricQuery;
import com.niallmccarra.copperfjord.model.statistic.MetricStatistic;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/**
 * Checks each statistic and filter against known readings in a real Postgres. Each test's data is
 * rolled back.
 *
 * <p>Known data, inside the one-day range starting at {@code DAY}: Eyre Square temperature 10, 20
 * and 30, Eyre Square humidity 80, and Salthill temperature 5.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class JdbcMetricStatisticsRepositoryTest {

  private static final Instant DAY = Instant.parse("2026-11-28T00:00:00Z");
  private static final DateRange ONE_DAY = new DateRange(DAY, DAY.plus(Duration.ofDays(1)));

  // The SQL implementations directly, not the cache in front of them.
  @Autowired private JdbcMetricStatisticsRepository statistics;
  @Autowired private SensorRepository sensors;
  @Autowired private ReadingRepository readings;

  private SensorId eyreSquare;
  private SensorId salthill;

  @BeforeEach
  void storeKnownReadings() {
    eyreSquare = sensors.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049))).id();
    salthill = sensors.add(new NewSensor("Salthill", new Coordinates(53.259, -9.078))).id();
    readings.addAll(
        List.of(
            reading(eyreSquare, MetricType.TEMPERATURE, 10, 1),
            reading(eyreSquare, MetricType.TEMPERATURE, 20, 2),
            reading(eyreSquare, MetricType.TEMPERATURE, 30, 3),
            reading(eyreSquare, MetricType.HUMIDITY, 80, 1),
            reading(salthill, MetricType.TEMPERATURE, 5, 1)));
  }

  @ParameterizedTest
  @CsvSource({"MIN, 10", "MAX, 30", "AVG, 20"})
  void computesEachStatistic(Statistic statistic, double expected) {
    var results = compute(Set.of(eyreSquare), Set.of(MetricType.TEMPERATURE), statistic, ONE_DAY);

    assertThat(results)
        .containsExactly(new MetricStatistic(eyreSquare, MetricType.TEMPERATURE, expected, 3));
  }

  @Test
  void returnsOneResultPerSensorAndMetricInOrder() {
    var results =
        compute(
            Set.of(), Set.of(MetricType.TEMPERATURE, MetricType.HUMIDITY), Statistic.AVG, ONE_DAY);

    assertThat(results)
        .containsExactly(
            new MetricStatistic(eyreSquare, MetricType.HUMIDITY, 80, 1),
            new MetricStatistic(eyreSquare, MetricType.TEMPERATURE, 20, 3),
            new MetricStatistic(salthill, MetricType.TEMPERATURE, 5, 1));
  }

  @Test
  void filtersBySensor() {
    var results = compute(Set.of(salthill), Set.of(MetricType.TEMPERATURE), Statistic.AVG, ONE_DAY);

    assertThat(results).extracting(MetricStatistic::sensorId).containsExactly(salthill);
  }

  @Test
  void filtersByMetric() {
    var results = compute(Set.of(), Set.of(MetricType.HUMIDITY), Statistic.AVG, ONE_DAY);

    assertThat(results).extracting(MetricStatistic::metric).containsExactly(MetricType.HUMIDITY);
  }

  @Test
  void leavesOutSensorAndMetricCombinationsWithNoReadings() {
    var results = compute(Set.of(salthill), Set.of(MetricType.HUMIDITY), Statistic.AVG, ONE_DAY);

    assertThat(results).isEmpty();
  }

  @Test
  void includesAReadingAtFromAndExcludesOneAtTo() {
    var next = new DateRange(DAY.plus(Duration.ofDays(1)), DAY.plus(Duration.ofDays(2)));
    readings.addAll(
        List.of(
            new MetricReading(eyreSquare, MetricType.WIND_SPEED, 12, next.from()),
            new MetricReading(eyreSquare, MetricType.WIND_SPEED, 99, next.to())));

    var results = compute(Set.of(eyreSquare), Set.of(MetricType.WIND_SPEED), Statistic.MAX, next);

    assertThat(results)
        .containsExactly(new MetricStatistic(eyreSquare, MetricType.WIND_SPEED, 12, 1));
  }

  private List<MetricStatistic> compute(
      Set<SensorId> sensorIds, Set<MetricType> metrics, Statistic statistic, DateRange range) {
    return statistics.compute(new MetricQuery(sensorIds, metrics, statistic, range));
  }

  private static MetricReading reading(
      SensorId sensor, MetricType metric, double value, int hourOfDay) {
    return new MetricReading(sensor, metric, value, DAY.plus(Duration.ofHours(hourOfDay)));
  }
}
