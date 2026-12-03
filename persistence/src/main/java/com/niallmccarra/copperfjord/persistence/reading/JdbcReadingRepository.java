package com.niallmccarra.copperfjord.persistence.reading;

import com.niallmccarra.copperfjord.exceptions.ConflictingReadingException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.model.reading.ReadingConflict;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implements {@link ReadingRepository} with JDBC batch inserts. Readings are written in bulk
 * (ingestion and fixtures), and Hibernate can't batch inserts into a table with database-generated
 * IDs.
 *
 * <p>A reading already stored for the same sensor, metric and time is skipped, so a sensor that
 * retries can't create a duplicate. If its stored value differs, the write is a conflict and is
 * rolled back. The database's unique constraint decides which reading is stored first, so
 * concurrent writes can't race.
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

  /** The stored values of the given keys, passed as three arrays of the same length. */
  private static final String STORED_VALUES =
      """
      SELECT sensor_id, metric_type, recorded_at, value
      FROM metric_reading
      WHERE (sensor_id, metric_type, recorded_at) IN (
          SELECT * FROM unnest(?::bigint[], ?::varchar[], ?::timestamptz[]))
      """;

  private final JdbcTemplate jdbc;

  JdbcReadingRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * {@inheritDoc}
   *
   * <p>Each insert affects 1 row if stored, or 0 if skipped by {@code ON CONFLICT}. The Postgres
   * driver reports these real counts as long as {@code reWriteBatchedInserts} is off, its default.
   * Skipped readings are then compared with the stored ones in a single query.
   */
  @Override
  @Transactional
  public int addAll(List<MetricReading> readings) {
    if (readings.isEmpty()) {
      return 0;
    }
    int[][] counts =
        jdbc.batchUpdate(
            INSERT,
            readings,
            BATCH_SIZE,
            (statement, reading) -> {
              statement.setLong(1, reading.sensorId().value());
              statement.setString(2, reading.type().name());
              statement.setDouble(3, reading.value());
              statement.setObject(4, utc(reading.recordedAt()));
            });
    var skipped = new ArrayList<MetricReading>();
    int index = 0;
    for (int[] chunk : counts) {
      for (int count : chunk) {
        if (count == 0) {
          skipped.add(readings.get(index));
        }
        index++;
      }
    }
    rejectConflicts(skipped);
    return readings.size() - skipped.size();
  }

  /**
   * Throws if any skipped reading's stored value differs from the one sent. Throwing rolls back the
   * transaction, so nothing from the write is stored.
   */
  private void rejectConflicts(List<MetricReading> skipped) {
    if (skipped.isEmpty()) {
      return;
    }
    Map<Key, Double> stored = new HashMap<>();
    jdbc.query(
        STORED_VALUES,
        statement -> {
          var connection = statement.getConnection();
          statement.setArray(
              1,
              connection.createArrayOf(
                  "bigint", skipped.stream().map(r -> r.sensorId().value()).toArray()));
          statement.setArray(
              2,
              connection.createArrayOf(
                  "varchar", skipped.stream().map(r -> r.type().name()).toArray()));
          statement.setArray(
              3,
              connection.createArrayOf(
                  "varchar", skipped.stream().map(r -> r.recordedAt().toString()).toArray()));
        },
        row -> {
          var key =
              new Key(
                  new SensorId(row.getLong("sensor_id")),
                  MetricType.valueOf(row.getString("metric_type")),
                  row.getObject("recorded_at", OffsetDateTime.class).toInstant());
          stored.put(key, row.getDouble("value"));
        });
    var conflicts = new ArrayList<ReadingConflict>();
    for (var reading : skipped) {
      Double storedValue = stored.get(Key.of(reading));
      if (storedValue != null && Double.compare(storedValue, reading.value()) != 0) {
        conflicts.add(
            new ReadingConflict(
                reading.sensorId(),
                reading.type(),
                reading.recordedAt(),
                storedValue,
                reading.value()));
      }
    }
    if (!conflicts.isEmpty()) {
      throw new ConflictingReadingException(conflicts);
    }
  }

  private static OffsetDateTime utc(Instant instant) {
    return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
  }

  /** What makes a reading unique: the columns of the table's unique constraint. */
  private record Key(SensorId sensorId, MetricType metric, Instant recordedAt) {

    static Key of(MetricReading reading) {
      return new Key(reading.sensorId(), reading.type(), reading.recordedAt());
    }
  }
}
