package com.niallmccarra.copperfjord.persistence.statistic;

import static org.assertj.core.api.Assertions.assertThat;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.model.statistic.DateRange;
import com.niallmccarra.copperfjord.model.statistic.MetricQuery;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import com.niallmccarra.copperfjord.repository.MetricStatisticsRepository;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The cache as the application sees it, through the repository interfaces, against Postgres. Not
 * transactional: eviction waits for a commit, so each test commits and then deletes its own data.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MetricStatisticsCacheIntegrationTest {

  private static final DateRange LAST_WEEK =
      new DateRange(Instant.parse("2026-11-16T00:00:00Z"), Instant.parse("2026-11-23T00:00:00Z"));

  @Autowired private MetricStatisticsRepository statistics;
  @Autowired private ReadingRepository readings;
  @Autowired private SensorRepository sensors;
  @Autowired private MetricStatisticsCache cache;
  @Autowired private JdbcTemplate jdbc;

  private SensorId sensor;
  private MetricQuery query;

  @BeforeEach
  void setUp() {
    cache.clear();
    sensor = sensors.add(new NewSensor("Cache test sensor", new Coordinates(53.27, -9.05))).id();
    query =
        new MetricQuery(Set.of(sensor), Set.of(MetricType.TEMPERATURE), Statistic.MAX, LAST_WEEK);
    readings.addAll(List.of(reading(10, "2026-11-17T12:00:00Z")));
  }

  @AfterEach
  void deleteTestData() {
    jdbc.update("DELETE FROM metric_reading WHERE sensor_id = ?", sensor.value());
    jdbc.update("DELETE FROM sensor WHERE id = ?", sensor.value());
    cache.clear();
  }

  @Test
  void repeatedQueriesAreServedFromTheCache() {
    assertThat(maxTemperature()).isEqualTo(10);

    // Written behind the cache's back, so only a fresh query would see it.
    jdbc.update(
        "INSERT INTO metric_reading (sensor_id, metric_type, value, recorded_at) VALUES (?, ?, ?, ?)",
        sensor.value(),
        MetricType.TEMPERATURE.name(),
        30.0,
        Timestamp.from(Instant.parse("2026-11-18T12:00:00Z")));

    assertThat(maxTemperature()).isEqualTo(10);
  }

  @Test
  void aLateReadingEvictsTheAffectedEntries() {
    assertThat(maxTemperature()).isEqualTo(10);

    readings.addAll(List.of(reading(30, "2026-11-18T12:00:00Z")));

    assertThat(maxTemperature()).isEqualTo(30);
  }

  private double maxTemperature() {
    return statistics.compute(query).getFirst().value();
  }

  private MetricReading reading(double value, String recordedAt) {
    return new MetricReading(sensor, MetricType.TEMPERATURE, value, Instant.parse(recordedAt));
  }
}
