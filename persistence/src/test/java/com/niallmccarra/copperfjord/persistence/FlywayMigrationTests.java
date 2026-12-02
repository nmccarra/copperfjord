package com.niallmccarra.copperfjord.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Checks the schema Flyway creates in a real Postgres. Each test's data is rolled back. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class FlywayMigrationTests {

  @Autowired private JdbcTemplate jdbc;

  @Test
  void appliesTheV1Migration() {
    Boolean success =
        jdbc.queryForObject(
            "SELECT success FROM flyway_schema_history WHERE version = '1'", Boolean.class);

    assertThat(success).isTrue();
  }

  @Test
  void appliesTheV2Migration() {
    Boolean success =
        jdbc.queryForObject(
            "SELECT success FROM flyway_schema_history WHERE version = '2'", Boolean.class);

    assertThat(success).isTrue();
  }

  @Test
  void indexesReadingsUniquelyBySensorMetricAndTime() {
    var definitions =
        jdbc.queryForList(
            "SELECT indexdef FROM pg_indexes WHERE tablename = 'metric_reading'"
                + " AND indexdef LIKE '%(sensor_id, metric_type, recorded_at)%'",
            String.class);

    // One index, not two: the unique one replaced V1's plain index on the same columns.
    assertThat(definitions).singleElement().asString().contains("UNIQUE INDEX");
  }

  @Test
  void rejectsADuplicateReadingWithoutOnConflict() {
    Long sensorId =
        jdbc.queryForObject(
            "INSERT INTO sensor (name, latitude, longitude) VALUES ('Eyre Square', 53.274, -9.049)"
                + " RETURNING id",
            Long.class);
    String insert =
        """
        INSERT INTO metric_reading (sensor_id, metric_type, value, recorded_at)
        VALUES (?, 'TEMPERATURE', 9.4, '2026-11-28T12:00:00Z')
        """;
    jdbc.update(insert, sensorId);

    assertThatThrownBy(() -> jdbc.update(insert, sensorId))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void storesTimestampsWithTimeZone() {
    var types =
        jdbc.queryForList(
            """
            SELECT DISTINCT data_type FROM information_schema.columns
            WHERE table_name IN ('sensor', 'metric_reading')
              AND column_name IN ('created_at', 'recorded_at', 'received_at')
            """,
            String.class);

    assertThat(types).containsExactly("timestamp with time zone");
  }

  @Test
  void rejectsReadingsForUnknownSensors() {
    assertThatThrownBy(() ->
            jdbc.update(
                """
                INSERT INTO metric_reading (sensor_id, metric_type, value, recorded_at)
                VALUES (999999, 'TEMPERATURE', 9.4, now())
                """))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void rejectsSensorsWithInvalidCoordinates() {
    assertThatThrownBy(() ->
            jdbc.update("INSERT INTO sensor (name, latitude, longitude) VALUES ('Nowhere', 91, 0)"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void rejectsDuplicateSensorNames() {
    String insert = "INSERT INTO sensor (name, latitude, longitude) VALUES (?, 53.274, -9.049)";
    jdbc.update(insert, "Eyre Square");

    assertThatThrownBy(() -> jdbc.update(insert, "Eyre Square"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}
