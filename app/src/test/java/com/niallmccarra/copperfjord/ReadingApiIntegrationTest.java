package com.niallmccarra.copperfjord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * End to end through the real application: controller, use case with the real clock, persistence
 * adapter and Postgres. Each test's data is rolled back.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ReadingApiIntegrationTest {

  @Autowired private WebApplicationContext context;
  @Autowired private SensorRepository sensors;
  @Autowired private JdbcTemplate jdbc;

  private MockMvc mvc;
  private long sensorId;

  /** A recent time, within the limits on reading times wherever the test runs. */
  private String anHourAgo;

  @BeforeEach
  void setUp() {
    anHourAgo = Instant.now().minus(1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS).toString();
    mvc = MockMvcBuilders.webAppContextSetup(context).build();
    sensorId =
        sensors.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049))).id().value();
  }

  @Test
  void storesEveryMetricWithTheReportedTime() throws Exception {
    submit(sensorId, anHourAgo, "{\"temperature\": 9.4, \"humidity\": 82, \"wind_speed\": 22}")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.inserted").value(3))
        .andExpect(jsonPath("$.duplicates").value(0));

    var rows =
        jdbc.queryForList(
            "SELECT metric_type, value FROM metric_reading WHERE sensor_id = ? ORDER BY metric_type",
            sensorId);
    assertThat(rows)
        .extracting(row -> row.get("metric_type") + "=" + row.get("value"))
        .containsExactly("HUMIDITY=82.0", "TEMPERATURE=9.4", "WIND_SPEED=22.0");
  }

  @Test
  void aRetriedSubmissionStoresEachReadingOnceAndReturns200() throws Exception {
    var metrics = "{\"temperature\": 9.4, \"humidity\": 82}";
    submit(sensorId, anHourAgo, metrics).andExpect(status().isCreated());

    submit(sensorId, anHourAgo, metrics)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.inserted").value(0))
        .andExpect(jsonPath("$.duplicates").value(2));

    assertThat(countReadings()).isEqualTo(2);
  }

  @Test
  void aPartlyRepeatedSubmissionStoresOnlyTheNewReadings() throws Exception {
    submit(sensorId, anHourAgo, "{\"temperature\": 9.4}").andExpect(status().isCreated());

    submit(sensorId, anHourAgo, "{\"temperature\": 9.4, \"humidity\": 82}")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.inserted").value(1))
        .andExpect(jsonPath("$.duplicates").value(1));

    assertThat(countReadings()).isEqualTo(2);
  }

  @Test
  void aDifferentValueForAStoredReadingIs409AndKeepsTheStoredValue() throws Exception {
    submit(sensorId, anHourAgo, "{\"temperature\": 9.4}").andExpect(status().isCreated());

    submit(sensorId, anHourAgo, "{\"temperature\": 10.1}")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.conflicts[0].metric").value("temperature"))
        .andExpect(jsonPath("$.conflicts[0].storedValue").value(9.4))
        .andExpect(jsonPath("$.conflicts[0].sentValue").value(10.1));

    assertThat(
            jdbc.queryForList(
                "SELECT value FROM metric_reading WHERE sensor_id = ?", Double.class, sensorId))
        .containsExactly(9.4);
  }

  /**
   * A conflict stores nothing from the request, not even its new metrics. Runs outside the test
   * transaction, so a partial write would really be committed, and cleans up after itself.
   */
  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void aConflictStoresNothingFromTheRequest() throws Exception {
    try {
      submit(sensorId, anHourAgo, "{\"temperature\": 9.4}").andExpect(status().isCreated());

      submit(sensorId, anHourAgo, "{\"temperature\": 10.1, \"humidity\": 82}")
          .andExpect(status().isConflict());

      assertThat(countReadings()).isEqualTo(1);
    } finally {
      jdbc.update("DELETE FROM metric_reading WHERE sensor_id = ?", sensorId);
      jdbc.update("DELETE FROM sensor WHERE id = ?", sensorId);
    }
  }

  @Test
  void rejectsAFutureTimeAgainstTheRealClock() throws Exception {
    var nextHour = Instant.now().plus(1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);

    submit(sensorId, nextHour.toString(), "{\"temperature\": 9.4}")
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.detail")
                .value(startsWith("Reading time " + nextHour + " is more than 5 minutes ahead")));
    assertThat(countReadings()).isZero();
  }

  @Test
  void rejectsATimeOlderThanTheMaximumAgeAgainstTheRealClock() throws Exception {
    var eightDaysAgo = Instant.now().minus(8, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

    submit(sensorId, eightDaysAgo.toString(), "{\"temperature\": 9.4}")
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.detail")
                .value(startsWith("Reading time " + eightDaysAgo + " is more than 7 days old")));
    assertThat(countReadings()).isZero();
  }

  @Test
  void storesNothingWhenOneValueIsOutOfRange() throws Exception {
    submit(sensorId, anHourAgo, "{\"temperature\": 9.4, \"humidity\": 140}")
        .andExpect(status().isBadRequest());

    assertThat(countReadings()).isZero();
  }

  @Test
  void returns404ForAnUnknownSensor() throws Exception {
    submit(999_999, anHourAgo, "{\"temperature\": 9.4}").andExpect(status().isNotFound());
  }

  private ResultActions submit(long sensor, String recordedAt, String metrics) throws Exception {
    return mvc.perform(
        post("/api/v1/sensors/{id}/readings", sensor)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"recordedAt\": \"%s\", \"metrics\": %s}".formatted(recordedAt, metrics)));
  }

  private int countReadings() {
    Integer count =
        jdbc.queryForObject(
            "SELECT count(*) FROM metric_reading WHERE sensor_id = ?", Integer.class, sensorId);
    return count == null ? 0 : count;
  }
}
