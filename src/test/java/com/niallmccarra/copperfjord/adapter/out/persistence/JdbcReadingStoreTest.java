package com.niallmccarra.copperfjord.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.niallmccarra.copperfjord.TestcontainersConfiguration;
import com.niallmccarra.copperfjord.model.Coordinates;
import com.niallmccarra.copperfjord.model.MetricReading;
import com.niallmccarra.copperfjord.model.MetricType;
import com.niallmccarra.copperfjord.model.NewSensor;
import com.niallmccarra.copperfjord.model.SensorId;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tests the {@link ReadingRepository} port against a real Postgres. Each test's data is rolled
 * back.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class JdbcReadingStoreTest {

  private static final Instant NOON = Instant.parse("2026-11-28T12:00:00Z");

  @Autowired private ReadingRepository readings;
  @Autowired private SensorRepository sensors;
  @Autowired private JdbcTemplate jdbc;

  private SensorId sensorId;

  @BeforeEach
  void addSensor() {
    sensorId = sensors.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049))).id();
  }

  @Test
  void storesEveryReadingWithItsFields() {
    readings.addAll(
        List.of(
            new MetricReading(sensorId, MetricType.TEMPERATURE, 9.4, NOON),
            new MetricReading(sensorId, MetricType.HUMIDITY, 82, NOON)));

    var rows =
        jdbc.queryForList(
            "SELECT sensor_id, metric_type, value, recorded_at FROM metric_reading"
                + " WHERE sensor_id = ? ORDER BY metric_type",
            sensorId.value());

    assertThat(rows).hasSize(2);
    assertThat(rows.get(0))
        .containsEntry("sensor_id", sensorId.value())
        .containsEntry("metric_type", "HUMIDITY")
        .containsEntry("value", 82.0);
    assertThat(rows.get(1)).containsEntry("metric_type", "TEMPERATURE").containsEntry("value", 9.4);
  }

  @Test
  void keepsTheRecordedInstantExactly() {
    readings.addAll(List.of(new MetricReading(sensorId, MetricType.TEMPERATURE, 9.4, NOON)));

    var recordedAt =
        jdbc.queryForObject(
            "SELECT recorded_at FROM metric_reading WHERE sensor_id = ?",
            OffsetDateTime.class,
            sensorId.value());

    assertThat(recordedAt.toInstant()).isEqualTo(NOON);
  }

  @Test
  void setsTheReceivedTime() {
    readings.addAll(List.of(new MetricReading(sensorId, MetricType.TEMPERATURE, 9.4, NOON)));

    var received =
        jdbc.queryForObject(
            "SELECT count(*) FROM metric_reading WHERE sensor_id = ? AND received_at IS NOT NULL",
            Integer.class,
            sensorId.value());

    assertThat(received).isEqualTo(1);
  }

  @Test
  void doesNothingForAnEmptyList() {
    readings.addAll(List.of());

    assertThat(countReadings()).isZero();
  }

  @Test
  void rejectsReadingsForAnUnknownSensor() {
    var unknown = new SensorId(999_999);

    assertThatThrownBy(() ->
            readings.addAll(List.of(new MetricReading(unknown, MetricType.TEMPERATURE, 9.4, NOON))))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  /**
   * A write larger than one chunk, where only the last reading fails, must store nothing. Runs
   * outside the test transaction, so a partial write would really be committed, and cleans up after
   * itself because nothing is rolled back.
   */
  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void storesNothingWhenAnyReadingInAMultiChunkWriteFails() {
    var batch = new ArrayList<MetricReading>();
    for (int i = 0; i < JdbcReadingStore.BATCH_SIZE; i++) {
      batch.add(new MetricReading(sensorId, MetricType.TEMPERATURE, 9.4, NOON.plusSeconds(i)));
    }
    batch.add(new MetricReading(new SensorId(999_999), MetricType.TEMPERATURE, 9.4, NOON));
    try {
      assertThatThrownBy(() -> readings.addAll(batch))
          .isInstanceOf(DataIntegrityViolationException.class);

      assertThat(countReadings()).isZero();
    } finally {
      jdbc.update("DELETE FROM metric_reading WHERE sensor_id = ?", sensorId.value());
      jdbc.update("DELETE FROM sensor WHERE id = ?", sensorId.value());
    }
  }

  private int countReadings() {
    Integer count =
        jdbc.queryForObject(
            "SELECT count(*) FROM metric_reading WHERE sensor_id = ?",
            Integer.class,
            sensorId.value());
    return count == null ? 0 : count;
  }
}
