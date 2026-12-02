package com.niallmccarra.copperfjord.persistence;

import com.niallmccarra.copperfjord.model.MetricReading;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implements {@link ReadingRepository} with JDBC batch inserts. Readings are written in bulk
 * (ingestion and fixtures), and Hibernate can't batch inserts into a table with database-generated
 * IDs.
 *
 * <p>A reading already stored for the same sensor, metric and time is skipped, so a sensor that
 * retries can't create a duplicate. The first value stored wins. The database's unique constraint
 * decides, so concurrent retries can't race.
 *
 * <p>Large writes are sent in chunks of {@link #BATCH_SIZE} to bound memory and statement size.
 * Each chunk is a separate JDBC batch, so the method is {@code @Transactional} to keep the whole
 * write all-or-nothing.
 */
@Component
class JdbcReadingRepository implements ReadingRepository {

  static final int BATCH_SIZE = 500;

  private static final String INSERT =
      """
      INSERT INTO metric_reading (sensor_id, metric_type, value, recorded_at) VALUES (?, ?, ?, ?)
      ON CONFLICT (sensor_id, metric_type, recorded_at) DO NOTHING
      """;

  private final JdbcTemplate jdbc;

  JdbcReadingRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  @Transactional
  public void addAll(List<MetricReading> readings) {
    if (readings.isEmpty()) {
      return;
    }
    jdbc.batchUpdate(
        INSERT,
        readings,
        BATCH_SIZE,
        (statement, reading) -> {
          statement.setLong(1, reading.sensorId().value());
          statement.setString(2, reading.type().name());
          statement.setDouble(3, reading.value());
          statement.setObject(4, OffsetDateTime.ofInstant(reading.recordedAt(), ZoneOffset.UTC));
        });
  }
}
