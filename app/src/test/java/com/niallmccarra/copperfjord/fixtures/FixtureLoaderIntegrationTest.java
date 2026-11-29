package com.niallmccarra.copperfjord.fixtures;

import static org.assertj.core.api.Assertions.assertThat;

import com.niallmccarra.copperfjord.model.Sensor;
import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Starts the app with the {@code fixtures} profile and two days of history, so the loader runs at
 * startup against its own Testcontainers Postgres.
 */
@SpringBootTest(properties = "fixtures.history-days=2")
@ActiveProfiles("fixtures")
@Import(TestcontainersConfiguration.class)
class FixtureLoaderIntegrationTest {

  private static final int READINGS_PER_SENSOR =
      2 * 96 * 3; // 2 days, 15-minute intervals, 3 metrics

  @Autowired private SensorRepository sensors;
  @Autowired private JdbcTemplate jdbc;
  @Autowired private FixtureLoader loader;

  @Test
  void registersTheSevenGalwaySensors() {
    assertThat(sensors.findAll())
        .extracting(Sensor::name)
        .containsExactlyElementsOf(GalwaySensor.ALL.stream().map(GalwaySensor::name).toList());
  }

  @Test
  void loadsTheHistoryForEverySensor() {
    assertThat(countReadings()).isEqualTo(GalwaySensor.ALL.size() * READINGS_PER_SENSOR);
  }

  @Test
  void historyReachesTheCurrentQuarterHourAndIsNeverInTheFuture() {
    var latest =
        jdbc.queryForObject("SELECT max(recorded_at) FROM metric_reading", OffsetDateTime.class)
            .toInstant();

    assertThat(latest).isBeforeOrEqualTo(Instant.now());
    assertThat(latest).isAfter(Instant.now().minus(Duration.ofMinutes(15)));
  }

  @Test
  void skipsWhenSensorsAlreadyExist() {
    var before = countReadings();

    loader.run(new DefaultApplicationArguments());

    assertThat(countReadings()).isEqualTo(before);
    assertThat(sensors.findAll()).hasSize(GalwaySensor.ALL.size());
  }

  @Test
  void alignsToTheStartOfTheInterval() {
    var aligned =
        FixtureLoader.alignToInterval(
            Instant.parse("2026-11-28T14:52:31Z"), Duration.ofMinutes(15));

    assertThat(aligned).isEqualTo(Instant.parse("2026-11-28T14:45:00Z"));
  }

  private int countReadings() {
    Integer count = jdbc.queryForObject("SELECT count(*) FROM metric_reading", Integer.class);
    return count == null ? 0 : count;
  }
}
